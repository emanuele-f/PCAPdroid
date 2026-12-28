/*
 * This file is part of PCAPdroid.
 *
 * PCAPdroid is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * PCAPdroid is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with PCAPdroid.  If not, see <http://www.gnu.org/licenses/>.
 *
 * Copyright 2020-26 - Emanuele Faranda
 */

package com.emanuelef.remote_capture.model;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.collection.ArraySet;
import androidx.preference.PreferenceManager;

import com.emanuelef.remote_capture.Billing;
import com.emanuelef.remote_capture.BuildConfig;
import com.emanuelef.remote_capture.MitmAddon;
import com.emanuelef.remote_capture.Utils;

import java.util.Set;

public class Prefs {
    public static final String DUMP_NONE = "none";
    public static final String DUMP_HTTP_SERVER = "http_server";
    public static final String DUMP_UDP_EXPORTER = "udp_exporter";
    public static final String DUMP_TCP_EXPORTER = "tcp_exporter";
    public static final String DUMP_PCAP_FILE = "pcap_file";
    public static final String DEFAULT_DUMP_MODE = DUMP_NONE;

    public static final String IP_MODE_IPV4_ONLY = "ipv4";
    public static final String IP_MODE_IPV6_ONLY = "ipv6";
    public static final String IP_MODE_BOTH = "both";
    public static final String IP_MODE_DEFAULT = IP_MODE_IPV4_ONLY;

    public static final String BLOCK_QUIC_MODE_NEVER = "never";
    public static final String BLOCK_QUIC_MODE_ALWAYS = "always";
    public static final String BLOCK_QUIC_MODE_TO_DECRYPT = "to_decrypt";
    public static final String BLOCK_QUIC_MODE_DEFAULT = BLOCK_QUIC_MODE_NEVER;

    public static final String PROXY_TYPE_NONE = "none";
    public static final String PROXY_TYPE_SOCKS5 = "socks5";
    public static final String PROXY_TYPE_HTTP = "http";
    public static final String PROXY_TYPE_DEFAULT = PROXY_TYPE_NONE;

    public static final String PAYLOAD_MODE_NONE = "none";
    public static final String PAYLOAD_MODE_MINIMAL = "minimal";
    public static final String PAYLOAD_MODE_FULL = "full";
    public static final String DEFAULT_PAYLOAD_MODE = PAYLOAD_MODE_MINIMAL;

    // used to initialize the whitelist with some safe defaults
    public static final int FIREWALL_WHITELIST_INIT_VER = 1;

    // legacy storage key (kept for backwards compatibility with existing user prefs); the value
    // may now be either an IP address or a domain name
    public static final String PREF_COLLECTOR_IP_KEY = "collector_ip_address";
    public static final String PREF_COLLECTOR_HOST_KEY = "collector_host";
    public static final String PREF_COLLECTOR_PORT_KEY = "collector_port";
    public static final String PREF_SOCKS5_PROXY_IP_KEY = "socks5_proxy_ip_address";
    public static final String PREF_SOCKS5_PROXY_HOST_KEY = "socks5_proxy_host";
    public static final String PREF_SOCKS5_PROXY_PORT_KEY = "socks5_proxy_port";
    public static final String PREF_HTTP_PROXY_HOST_KEY = "http_proxy_host";
    public static final String PREF_HTTP_PROXY_PORT_KEY = "http_proxy_port";
    public static final String PREF_CAPTURE_INTERFACE = "capture_interface";
    public static final String PREF_MALWARE_DETECTION = "malware_detection";
    public static final String PREF_FIREWALL = "firewall";
    public static final String PREF_TLS_DECRYPTION_KEY = "tls_decryption";
    public static final String PREF_APP_FILTER = "app_filter";
    public static final String PREF_APP_FILTER_ENABLED = "app_filter_enabled";
    public static final String PREF_HTTP_SERVER_PORT = "http_server_port";
    public static final String PREF_PCAP_DUMP_MODE = "pcap_dump_mode_v2";
    public static final String PREF_IP_MODE = "ip_mode";
    public static final String PREF_APP_LANGUAGE = "app_language";
    public static final String PREF_ROOT_CAPTURE = "root_capture";
    public static final String PREF_VISUALIZATION_MASK = "vis_mask";
    public static final String PREF_MALWARE_WHITELIST = "malware_whitelist";
    public static final String PREF_DUMP_EXTENSIONS = "dump_extensions";
    public static final String PREF_BLOCKLIST = "bl";
    public static final String PREF_FIREWALL_WHITELIST_MODE = "firewall_wl_mode";
    public static final String PREF_FIREWALL_WHITELIST_INIT_VER = "firewall_wl_init";
    public static final String PREF_FIREWALL_WHITELIST = "firewall_whitelist";
    public static final String PREF_DECRYPTION_LIST = "decryption_list";
    public static final String PREF_START_AT_BOOT = "start_at_boot";
    public static final String PREF_SNAPLEN = "snaplen";
    public static final String PREF_MAX_PKTS_PER_FLOW = "max_pkts_per_flow";
    public static final String PREF_MAX_DUMP_SIZE = "max_dump_size";
    public static final String PREF_SOCKS5_ENABLED_KEY = "socks5_enabled"; // deprecated, see migrate
    public static final String PREF_PROXY_TYPE_KEY = "proxy_type";
    public static final String PREF_SOCKS5_AUTH_ENABLED_KEY = "socks5_auth_enabled";
    public static final String PREF_SOCKS5_UDP_ENABLED_KEY = "socks5_udp_enabled";
    public static final String PREF_SOCKS5_DNS_OVER_TCP_KEY = "socks5_dns_over_tcp";
    public static final String PREF_SOCKS5_USERNAME_KEY = "socks5_username";
    public static final String PREF_SOCKS5_PASSWORD_KEY = "socks5_password";
    public static final String PREF_HTTP_PROXY_AUTH_ENABLED_KEY = "http_proxy_auth_enabled";
    public static final String PREF_HTTP_PROXY_DNS_OVER_TCP_KEY = "http_proxy_dns_over_tcp";
    public static final String PREF_HTTP_PROXY_USERNAME_KEY = "http_proxy_username";
    public static final String PREF_HTTP_PROXY_PASSWORD_KEY = "http_proxy_password";
    public static final String PREF_HTTP_PROXY_MITM_TRAFFIC_KEY = "http_proxy_mitm_traffic";
    public static final String PREF_TLS_DECRYPTION_SETUP_DONE = "tls_decryption_setup_ok";
    public static final String PREF_CA_INSTALLATION_SKIPPED = "ca_install_skipped";
    public static final String PREF_FULL_PAYLOAD = "full_payload";
    public static final String PREF_BLOCK_QUIC = "block_quic_mode";
    public static final String PREF_AUTO_BLOCK_PRIVATE_DNS = "auto_block_private_dns";
    public static final String PREF_APP_VERSION = "appver";
    public static final String PREF_LOCKDOWN_VPN_NOTICE_SHOWN = "vpn_lockdown_notice";
    public static final String PREF_VPN_EXCEPTIONS = "vpn_exceptions";
    public static final String PREF_PORT_MAPPING = "port_mapping";
    public static final String PREF_PORT_MAPPING_ENABLED = "port_mapping_enabled";
    public static final String PREF_PORT_MAPPING_EXEMPTIONS = "port_mapping_exemptions";
    public static final String PREF_BLOCK_NEW_APPS = "block_new_apps";
    public static final String PREF_PAYLOAD_NOTICE_ACK = "payload_notice";
    public static final String PREF_REMOTE_COLLECTOR_ACK = "remote_collector_notice";
    public static final String PREF_MITMPROXY_OPTS = "mitmproxy_opts";
    public static final String PREF_DNS_SERVER_V4 = "dns_v4";
    public static final String PREF_DNS_SERVER_V6 = "dns_v6";
    public static final String PREF_USE_SYSTEM_DNS = "system_dns";
    public static final String PREF_PCAPNG_ENABLED = "pcapng_format";
    public static final String PREF_RESTART_ON_DISCONNECT = "restart_on_disconnect";
    public static final String PREF_IGNORED_MITM_VERSION = "ignored_mitm_version";
    public static final String PREF_API_KEY = "api_key";
    public static final String PREF_FILENAME_PREFIX = "filename_prefix";
    public static final String PREF_CAPTURE_LIST = "capture_list";
    public static final String PREF_CONNECTIONS_LOG_SIZE = "max_connections";
    public static final String PREF_LOCAL_NETWORK_NOTICE_SHOWN = "local_network_notice";
    public static final String PREF_GEO_DB_AUTO_UPDATE = "geo_db_auto_update";
    public static final String PREF_GEO_DB_NEXT_UPDATE = "geo_db_next_update";
    public static final String PREF_AVAILABLE_SKUS = "available_skus";
    public static final String PREF_UNLOCK_TOKEN = "unlock_token";

    /* The default maximum connections to log into the ConnectionsRegister. Older connections are dropped.
     * Average Java-heap cost is ~2 KB per connection (covers payload-minimal mode and possible new additions);
     * base app overhead is ~8 MB. The user can override this via Prefs.PREF_CONNECTIONS_LOG_SIZE,
     * bounded by the device heap (see Prefs.getMaxConnectionsLogSize). */
    public static final int DEFAULT_CONNECTIONS_LOG_SIZE = 8192;
    public static final int MIN_CONNECTIONS_LOG_SIZE = 1024;

    // Java-heap budget used to derive the max selectable connections log size.
    // Per-connection cost is a conservative average that covers payload-minimal mode.
    private static final long BYTES_PER_CONNECTION = 2L * 1024;
    private static final long HEAP_BASE_OVERHEAD = 8L * 1024 * 1024;
    private static final long HEAP_RESERVE_MIN = 24L * 1024 * 1024;

    public enum DumpMode {
        NONE,
        HTTP_SERVER,
        PCAP_FILE,
        UDP_EXPORTER,
        TCP_EXPORTER
    }

    public enum IpMode {
        IPV4_ONLY,
        IPV6_ONLY,
        BOTH,
    }

    public enum BlockQuicMode {
        NEVER,
        ALWAYS,
        TO_DECRYPT
    }

    public enum ProxyType {
        NONE,
        SOCKS5,
        HTTP
    }

    public enum PayloadMode {
        NONE,
        MINIMAL,
        FULL
    }

    public static DumpMode getDumpMode(String pref) {
        switch (pref) {
            case DUMP_HTTP_SERVER:      return DumpMode.HTTP_SERVER;
            case DUMP_PCAP_FILE:        return DumpMode.PCAP_FILE;
            case DUMP_UDP_EXPORTER:     return DumpMode.UDP_EXPORTER;
            case DUMP_TCP_EXPORTER:     return DumpMode.TCP_EXPORTER;
            default:                    return DumpMode.NONE;
        }
    }

    public static IpMode getIPMode(String pref) {
        switch (pref) {
            case IP_MODE_IPV6_ONLY:     return IpMode.IPV6_ONLY;
            case IP_MODE_BOTH:          return IpMode.BOTH;
            default:                    return IpMode.IPV4_ONLY;
        }
    }

    public static BlockQuicMode getBlockQuicMode(String pref) {
        switch (pref) {
            case BLOCK_QUIC_MODE_ALWAYS:        return BlockQuicMode.ALWAYS;
            case BLOCK_QUIC_MODE_TO_DECRYPT:    return BlockQuicMode.TO_DECRYPT;
            default:                            return BlockQuicMode.NEVER;
        }
    }

    public static ProxyType getProxyType(String pref) {
        switch (pref) {
            case PROXY_TYPE_SOCKS5:     return ProxyType.SOCKS5;
            case PROXY_TYPE_HTTP:       return ProxyType.HTTP;
            default:                    return ProxyType.NONE;
        }
    }

    public static PayloadMode getPayloadMode(String pref) {
        switch (pref) {
            case PAYLOAD_MODE_MINIMAL:  return PayloadMode.MINIMAL;
            case PAYLOAD_MODE_FULL:     return PayloadMode.FULL;
            default:                    return PayloadMode.NONE;
        }
    }

    public static int getAppVersion(SharedPreferences p) {
        return p.getInt(PREF_APP_VERSION, 0);
    }

    public static void refreshAppVersion(SharedPreferences p) {
        p.edit().putInt(PREF_APP_VERSION, BuildConfig.VERSION_CODE).apply();
    }

    // converts the prefs written by older versions, also when restored from a settings backup
    public static void migrate(SharedPreferences p) {
        if (p.contains(PREF_SOCKS5_ENABLED_KEY)) {
            boolean socks5_enabled = p.getBoolean(PREF_SOCKS5_ENABLED_KEY, false);

            p.edit()
                    .putString(PREF_PROXY_TYPE_KEY, socks5_enabled ? PROXY_TYPE_SOCKS5 : PROXY_TYPE_NONE)
                    .remove(PREF_SOCKS5_ENABLED_KEY)
                    .apply();
        }
    }

    public static void setLockdownVpnNoticeShown(SharedPreferences p) {
        p.edit().putBoolean(PREF_LOCKDOWN_VPN_NOTICE_SHOWN, true).apply();
    }

    public static void setFirewallWhitelistInitialized(SharedPreferences p) {
        p.edit().putInt(PREF_FIREWALL_WHITELIST_INIT_VER, FIREWALL_WHITELIST_INIT_VER).apply();
    }

    public static void setPortMappingEnabled(SharedPreferences p, boolean enabled) {
        p.edit().putBoolean(PREF_PORT_MAPPING_ENABLED, enabled).apply();
    }

    public static void setLocalNetworkNoticeShown(SharedPreferences p) {
        p.edit().putBoolean(PREF_LOCAL_NETWORK_NOTICE_SHOWN, true).apply();
    }

    public static void setGeoDbNextUpdate(SharedPreferences p, long when) {
        p.edit().putLong(PREF_GEO_DB_NEXT_UPDATE, when).apply();
    }

    /* Prefs with defaults */
    public static String getCollectorHost(SharedPreferences p) { return(p.getString(PREF_COLLECTOR_HOST_KEY, "127.0.0.1")); }
    public static int getCollectorPort(SharedPreferences p)  { return(Integer.parseInt(p.getString(PREF_COLLECTOR_PORT_KEY, "1234"))); }
    public static DumpMode getDumpMode(SharedPreferences p)  { return(getDumpMode(p.getString(PREF_PCAP_DUMP_MODE, DEFAULT_DUMP_MODE))); }
    public static int getHttpServerPort(SharedPreferences p) { return(Integer.parseInt(p.getString(Prefs.PREF_HTTP_SERVER_PORT, "8080"))); }
    public static boolean getTlsDecryptionEnabled(SharedPreferences p) { return(p.getBoolean(PREF_TLS_DECRYPTION_KEY, false)); }
    public static ProxyType getProxyType(SharedPreferences p)       { return(getProxyType(p.getString(PREF_PROXY_TYPE_KEY, PROXY_TYPE_DEFAULT))); }
    public static String getProxyHost(SharedPreferences p, ProxyType t) { return(p.getString((t == ProxyType.HTTP) ? PREF_HTTP_PROXY_HOST_KEY : PREF_SOCKS5_PROXY_IP_KEY, "0.0.0.0")); }
    public static int getProxyPort(SharedPreferences p, ProxyType t) { return(Integer.parseInt(p.getString((t == ProxyType.HTTP) ? PREF_HTTP_PROXY_PORT_KEY : PREF_SOCKS5_PROXY_PORT_KEY, (t == ProxyType.HTTP) ? "8080" : "1080"))); }
    public static boolean isProxyAuthEnabled(SharedPreferences p, ProxyType t) { return(p.getBoolean((t == ProxyType.HTTP) ? PREF_HTTP_PROXY_AUTH_ENABLED_KEY : PREF_SOCKS5_AUTH_ENABLED_KEY, false)); }
    public static boolean isProxyUdpEnabled(SharedPreferences p, ProxyType t) { return((t == ProxyType.SOCKS5) && p.getBoolean(PREF_SOCKS5_UDP_ENABLED_KEY, false)); }
    public static boolean isProxyDnsOverTcpEnabled(SharedPreferences p, ProxyType t) { return(p.getBoolean((t == ProxyType.HTTP) ? PREF_HTTP_PROXY_DNS_OVER_TCP_KEY : PREF_SOCKS5_DNS_OVER_TCP_KEY, false)); }
    public static String getProxyUsername(SharedPreferences p, ProxyType t) { return(p.getString((t == ProxyType.HTTP) ? PREF_HTTP_PROXY_USERNAME_KEY : PREF_SOCKS5_USERNAME_KEY, "")); }
    public static String getProxyPassword(SharedPreferences p, ProxyType t) { return(p.getString((t == ProxyType.HTTP) ? PREF_HTTP_PROXY_PASSWORD_KEY : PREF_SOCKS5_PASSWORD_KEY, "")); }
    public static boolean isProxyMitmTrafficEnabled(SharedPreferences p, ProxyType t) { return((t == ProxyType.HTTP) && p.getBoolean(PREF_HTTP_PROXY_MITM_TRAFFIC_KEY, false)); }
    public static Set<String> getAppFilter(SharedPreferences p)     { return(isAppFilterEnabled(p) ? getAppFilterRaw(p) : new ArraySet<>()); }
    public static Set<String> getAppFilterRaw(SharedPreferences p)  { return(getStringSet(p, PREF_APP_FILTER)); }
    public static boolean isAppFilterEnabled(SharedPreferences p)   { return(p.getBoolean(PREF_APP_FILTER_ENABLED, true)); }
    public static IpMode getIPMode(SharedPreferences p)          { return(getIPMode(p.getString(PREF_IP_MODE, IP_MODE_DEFAULT))); }
    public static BlockQuicMode getBlockQuicMode(SharedPreferences p) { return(getBlockQuicMode(p.getString(PREF_BLOCK_QUIC, BLOCK_QUIC_MODE_DEFAULT))); }
    public static String getAppLocale(SharedPreferences p) {
        String lang = p.getString(PREF_APP_LANGUAGE, "system");
        if ("system".equals(lang))
            return null;
        return lang;
    }
    public static boolean isRootCaptureEnabled(SharedPreferences p) { return(Utils.isRootAvailable() && p.getBoolean(PREF_ROOT_CAPTURE, false)); }
    public static boolean isPcapdroidMetadataEnabled(SharedPreferences p) { return(p.getBoolean(PREF_DUMP_EXTENSIONS, false)); }
    public static String getCaptureInterface(SharedPreferences p) { return(p.getString(PREF_CAPTURE_INTERFACE, "@inet")); }
    public static boolean isMalwareDetectionEnabled(Context ctx, SharedPreferences p) {
        return(Billing.newInstance(ctx).isPurchased(Billing.MALWARE_DETECTION_SKU)
                && p.getBoolean(PREF_MALWARE_DETECTION, true));
    }
    public static boolean isFirewallEnabled(Context ctx, SharedPreferences p) {
        // NOTE: firewall can be disabled at runtime
        return(Billing.newInstance(ctx).isFirewallVisible()
                && p.getBoolean(PREF_FIREWALL, true));
    }
    public static boolean isPcapngEnabled(Context ctx, SharedPreferences p)  {
        return(Billing.newInstance(ctx).isPurchased(Billing.PCAPNG_SKU)
                && p.getBoolean(PREF_PCAPNG_ENABLED, true));
    }
    public static boolean startAtBoot(SharedPreferences p)        { return(p.getBoolean(PREF_START_AT_BOOT, false)); }
    public static boolean restartOnDisconnect(SharedPreferences p)        { return(p.getBoolean(PREF_RESTART_ON_DISCONNECT, false)); }
    public static boolean isTLSDecryptionSetupDone(SharedPreferences p)     { return(p.getBoolean(PREF_TLS_DECRYPTION_SETUP_DONE, false)); }
    public static boolean getFullPayloadMode(SharedPreferences p) { return(p.getBoolean(PREF_FULL_PAYLOAD, false)); }
    public static boolean isPrivateDnsBlockingEnabled(SharedPreferences p) { return(p.getBoolean(PREF_AUTO_BLOCK_PRIVATE_DNS, true)); }
    public static boolean lockdownVpnNoticeShown(SharedPreferences p)      { return(p.getBoolean(PREF_LOCKDOWN_VPN_NOTICE_SHOWN, false)); }
    public static boolean blockNewApps(SharedPreferences p)       { return(p.getBoolean(PREF_BLOCK_NEW_APPS, false)); }
    public static boolean isFirewallWhitelistMode(SharedPreferences p)     { return(p.getBoolean(PREF_FIREWALL_WHITELIST_MODE, false)); }
    public static boolean isFirewallWhitelistInitialized(SharedPreferences p) { return(p.getInt(PREF_FIREWALL_WHITELIST_INIT_VER, 0) == FIREWALL_WHITELIST_INIT_VER); }
    public static String getMitmproxyOpts(SharedPreferences p)    { return(p.getString(PREF_MITMPROXY_OPTS, "")); }
    public static boolean isPortMappingEnabled(SharedPreferences p) { return(p.getBoolean(PREF_PORT_MAPPING_ENABLED, true)); }
    public static boolean useSystemDns(SharedPreferences p)     { return(p.getBoolean(PREF_USE_SYSTEM_DNS, true)); }
    public static String getDnsServerV4(SharedPreferences p)    { return(p.getString(PREF_DNS_SERVER_V4, "9.9.9.10")); }
    public static String getDnsServerV6(SharedPreferences p)    { return(p.getString(PREF_DNS_SERVER_V6, "2620:fe::10")); }
    public static boolean isIgnoredMitmVersion(SharedPreferences p, String v) { return p.getString(PREF_IGNORED_MITM_VERSION, "").equals(v); }
    public static String getApiKey(SharedPreferences p)         { return(p.getString(PREF_API_KEY, "")); }
    public static String getFilenamePrefix(SharedPreferences p)     { return(p.getString(PREF_FILENAME_PREFIX, "PCAPdroid_")); }
    public static boolean localNetworkNoticeShown(SharedPreferences p)      { return(p.getBoolean(PREF_LOCAL_NETWORK_NOTICE_SHOWN, false)); }
    public static boolean isGeoDbAutoUpdateEnabled(SharedPreferences p)     { return(p.getBoolean(PREF_GEO_DB_AUTO_UPDATE, false)); }
    public static long getGeoDbNextUpdate(SharedPreferences p)      { return(p.getLong(PREF_GEO_DB_NEXT_UPDATE, 0)); }

    // Largest connections log size the current device's Java heap can safely host.
    // Rounded down to a power of two for a user-friendly dropdown.
    public static int getMaxConnectionsLogSize() {
        long heap = Runtime.getRuntime().maxMemory();
        long reserve = Math.max(HEAP_RESERVE_MIN, heap * 15 / 100);
        long available = heap - HEAP_BASE_OVERHEAD - reserve;
        if (available < (long) MIN_CONNECTIONS_LOG_SIZE * BYTES_PER_CONNECTION)
            return MIN_CONNECTIONS_LOG_SIZE;

        long maxConn = available / BYTES_PER_CONNECTION;
        int rounded = Integer.highestOneBit((int) Math.min(maxConn, Integer.MAX_VALUE));
        return Math.max(rounded, MIN_CONNECTIONS_LOG_SIZE);
    }

    public static int getConnectionsLogSize(SharedPreferences p) {
        int val;
        try {
            val = Integer.parseInt(p.getString(PREF_CONNECTIONS_LOG_SIZE, String.valueOf(DEFAULT_CONNECTIONS_LOG_SIZE)));
        } catch (NumberFormatException e) {
            val = DEFAULT_CONNECTIONS_LOG_SIZE;
        }

        int max = getMaxConnectionsLogSize();
        if (val > max)
            val = max;
        if (val < MIN_CONNECTIONS_LOG_SIZE)
            val = MIN_CONNECTIONS_LOG_SIZE;
        return val;
    }

    // Gets a StringSet from the prefs
    // The preference should either be a StringSet or a String
    // An empty set is returned as the default value
    @SuppressLint("MutatingSharedPrefs")
    public static @NonNull Set<String> getStringSet(SharedPreferences p, String key) {
        Set<String> rv = null;

        try {
            rv = p.getStringSet(key, null);
        } catch (ClassCastException e) {
            // retry with string
            String s = p.getString(key, "");

            if (!s.isEmpty()) {
                rv = new ArraySet<>();
                rv.add(s);
            }
        }

        if (rv == null)
            rv = new ArraySet<>();

        return rv;
    }

    public static String asString(Context ctx) {
        SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(ctx);

        // NOTE: possibly sensitive info like the collector IP address not shown
        return "DumpMode: " + getDumpMode(p) +
                "\nFullPayload: " + getFullPayloadMode(p) +
                "\nTLSDecryption: " + getTlsDecryptionEnabled(p) +
                "\nTLSSetupOk: " + isTLSDecryptionSetupDone(p) +
                "\nCAInstallSkipped: " + MitmAddon.isCAInstallationSkipped(ctx) +
                "\nBlockQuic: " + getBlockQuicMode(p) +
                "\nRootCapture: " + isRootCaptureEnabled(p) +
                "\nProxyType: " + getProxyType(p) +
                "\nProxyUDP: " + isProxyUdpEnabled(p, getProxyType(p)) +
                "\nProxyDnsOverTcp: " + isProxyDnsOverTcpEnabled(p, getProxyType(p)) +
                "\nProxyMitmTraffic: " + isProxyMitmTrafficEnabled(p, getProxyType(p)) +
                "\nBlockPrivateDns: " + isPrivateDnsBlockingEnabled(p) +
                "\nCaptureInterface: " + getCaptureInterface(p) +
                "\nMalwareDetection: " + isMalwareDetectionEnabled(ctx, p) +
                "\nFirewall: " + isFirewallEnabled(ctx, p) +
                "\nPCAPNG: " + isPcapngEnabled(ctx, p) +
                "\nBlockNewApps: " + blockNewApps(p) +
                "\nTargetApps: " + getAppFilter(p) +
                "\nIpMode: " + getIPMode(p) +
                "\nDumpExtensions: " + isPcapdroidMetadataEnabled(p) +
                "\nStartAtBoot: " + startAtBoot(p) +
                "\nConnectionsLogSize: " + getConnectionsLogSize(p);
    }
}
