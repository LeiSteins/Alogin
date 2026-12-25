use super::*;
use serde_json::Value;
use std::{
    fmt::Write,
    net::Ipv6Addr,
    time::{SystemTime, UNIX_EPOCH},
};

const PROGRAM: &str = "o4OBee1755497815";
const PAGE: &str = "cHAmjX1755497856";
const VERSION: &str = "4.2.2";

pub(super) fn login_page(url: &str) -> bool {
    let base = url.split(['?', '#']).next().unwrap_or_default();
    [
        "https://lgn.bjut.edu.cn/a79.htm",
        "https://lgn.bjut.edu.cn:443/a79.htm",
    ]
    .iter()
    .any(|candidate| base.eq_ignore_ascii_case(candidate))
}

fn nonce() -> u128 {
    1000 + SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .unwrap_or_default()
        .as_nanos()
        % 9000
}

fn unpack(body: &str, callback: &str) -> Option<Value> {
    let text = body.trim().strip_suffix(';').unwrap_or(body.trim()).trim();
    let json = text
        .strip_prefix(callback)?
        .trim()
        .strip_prefix('(')?
        .strip_suffix(')')?;
    serde_json::from_str(json).ok()
}

fn read(client: &impl Transport, ipv6: bool) -> Result<Value, String> {
    let (host, path, callback, version) = if ipv6 {
        (Host::Lgn6, "getipv6", "dr1004", VERSION)
    } else {
        (Host::Lgn, "chkstatus", "dr1002", "4.X")
    };
    let path = format!(
        "/drcom/{path}?callback={callback}&program_index={PROGRAM}&page_index={PAGE}&jsVersion={version}&v={}&lang=zh",
        nonce()
    );
    let response = client.get(host, false, &path)?;
    if !response.success() {
        return Err(strings::login_http_error(response.status));
    }
    unpack(&response.text(), callback).ok_or_else(|| strings::UNKNOWN_RESPONSE.into())
}

pub(super) fn status(client: &impl Transport) -> LoginStatus {
    let online = match read(client, false).ok().and_then(|v| v["result"].as_i64()) {
        Some(1) => Online::Yes,
        Some(0) => Online::No,
        _ => return LoginStatus::unknown(),
    };
    LoginStatus {
        online,
        verified_portal: Some(Portal::Lgn),
    }
}

fn addresses(
    client: &impl Transport,
    current: &impl Fn() -> bool,
) -> Result<Option<(String, String)>, String> {
    require_current(current)?;
    let state = read(client, false)?;
    require_current(current)?;
    match state["result"].as_i64() {
        Some(1) => return Ok(None),
        Some(0) => (),
        _ => return Err(strings::UNKNOWN.into()),
    }
    let ip = status_ipv4(&state).ok_or(strings::PORTAL_IP_UNAVAILABLE)?;
    let v6 = read(client, true)?;
    require_current(current)?;
    let raw = v6["ip"].as_str().unwrap_or_default().trim();
    if v6["result"] != 1
        || !raw.parse::<Ipv6Addr>().is_ok_and(|ip| {
            !ip.is_loopback()
                && !ip.is_unspecified()
                && !ip.is_multicast()
                && !ip.is_unicast_link_local()
                && ip.to_ipv4_mapped().is_none()
        })
    {
        return Err(strings::PORTAL_IP_UNAVAILABLE.into());
    }
    Ok(Some((ip, raw.to_owned())))
}

pub(super) fn login(
    client: &impl Transport,
    username: &str,
    password: &str,
    current: &impl Fn() -> bool,
) -> Result<LoginResult, String> {
    let Some((ip, ipv6)) = addresses(client, current)? else {
        return Ok(LoginResult::AlreadyOnline);
    };
    let Some(second) = addresses(client, current)? else {
        return Ok(LoginResult::AlreadyOnline);
    };
    if second.0 != ip || second.1 != ipv6 {
        return Err(strings::NETWORK_CHANGED.into());
    }
    let mut path = Zeroizing::new(String::from("/eportal/portal/login?"));
    for (key, value) in [
        ("callback", "dr1005"),
        ("login_method", "1"),
        ("user_account", username),
        ("user_password", password),
        ("wlan_user_ip", &ip),
        ("wlan_user_ipv6", &ipv6),
        ("wlan_user_mac", "000000000000"),
        ("wlan_vlan_id", "0"),
        ("wlan_ac_ip", ""),
        ("wlan_ac_name", ""),
        ("authex_enable", ""),
        ("jsVersion", VERSION),
        ("login_ip_type", "0"),
        ("terminal_type", "1"),
        ("lang", "zh-cn"),
        ("program_index", PROGRAM),
        ("page_index", PAGE),
    ] {
        write!(path, "{key}={}&", Zeroizing::new(xor(value)).as_str()).unwrap();
    }
    write!(path, "encrypt=1&v={}&lang=zh", nonce()).unwrap();
    require_current(current)?;
    let response = client.get(Host::Lgn, true, &path)?;
    require_current(current)?;
    if !response.success() {
        return Err(strings::login_http_error(response.status));
    }
    let body = response.text();
    match unpack(&body, "dr1005").and_then(|v| v["result"].as_i64()) {
        Some(1) => {
            let verified = status(client);
            require_current(current)?;
            if verified.online == Online::Yes {
                Ok(LoginResult::Success)
            } else {
                Ok(LoginResult::Unknown)
            }
        }
        Some(0) => match parse_login(&body) {
            result @ (LoginResult::AlreadyOnline | LoginResult::Failure(_)) => Ok(result),
            _ => Ok(LoginResult::Unknown),
        },
        _ => Ok(LoginResult::Unknown),
    }
}
