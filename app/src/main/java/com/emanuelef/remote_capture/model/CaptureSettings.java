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
 * Copyright 2021-26 - Emanuele Faranda
 */

package com.emanuelef.remote_capture.model;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

public class CaptureSettings implements Serializable {
    public Prefs.DumpMode dump_mode;
    public HashSet<String> app_filter;
    public String decryption_rules_json = "";
    public String collector_address;
    public int collector_port;
    public int http_server_port;
    public Prefs.ProxyType proxy_type;
    public boolean tls_decryption;
    public String proxy_host;
    public int proxy_port;
    public boolean proxy_udp;
    public boolean proxy_dns_over_tcp;
    public String proxy_username;
    public String proxy_password;
    public boolean proxy_mitm_traffic;
    public Prefs.IpMode ip_mode;
    public String input_pcap_path;
    public boolean root_capture;
    public boolean dump_extensions;
    public boolean full_payload;
    public Prefs.BlockQuicMode block_quic_mode;
    public boolean auto_block_private_dns;
    public boolean pcapng_format;
    public String capture_interface;
    public String pcap_uri = "";
    public String pcap_name = "";
    public String sslkeylog_name = "";
    public boolean api_capture;
    public int snaplen = 0;
    public int max_pkts_per_flow = 0;
    public int max_dump_size = 0;
    public String mitmproxy_opts;

    public CaptureSettings(Context ctx, SharedPreferences prefs) {
        dump_mode = Prefs.getDumpMode(prefs);
        app_filter = new HashSet<>(Prefs.getAppFilter(prefs));
        collector_address = Prefs.getCollectorHost(prefs);
        collector_port = Prefs.getCollectorPort(prefs);
        http_server_port = Prefs.getHttpServerPort(prefs);
        proxy_type = Prefs.getProxyType(prefs);
        proxy_host = Prefs.getProxyHost(prefs, proxy_type);
        proxy_port = Prefs.getProxyPort(prefs, proxy_type);
        proxy_udp = Prefs.isProxyUdpEnabled(prefs, proxy_type);
        proxy_dns_over_tcp = Prefs.isProxyDnsOverTcpEnabled(prefs, proxy_type);
        proxy_username = Prefs.isProxyAuthEnabled(prefs, proxy_type) ? Prefs.getProxyUsername(prefs, proxy_type) : "";
        proxy_password = Prefs.isProxyAuthEnabled(prefs, proxy_type) ? Prefs.getProxyPassword(prefs, proxy_type) : "";
        proxy_mitm_traffic = Prefs.isProxyMitmTrafficEnabled(prefs, proxy_type);
        ip_mode = Prefs.getIPMode(prefs);
        root_capture = Prefs.isRootCaptureEnabled(prefs);
        capture_interface = Prefs.getCaptureInterface(prefs);
        tls_decryption = Prefs.getTlsDecryptionEnabled(prefs);
        full_payload = Prefs.getFullPayloadMode(prefs);
        block_quic_mode = Prefs.getBlockQuicMode(prefs);
        auto_block_private_dns = Prefs.isPrivateDnsBlockingEnabled(prefs);
        mitmproxy_opts = Prefs.getMitmproxyOpts(prefs);
        pcapng_format = Prefs.isPcapngEnabled(ctx, prefs);
        dump_extensions = pcapng_format || Prefs.isPcapdroidMetadataEnabled(prefs);
        api_capture = false;
    }

    public CaptureSettings(Context ctx, Intent intent) {
        dump_mode = Prefs.getDumpMode(getString(intent, "pcap_dump_mode", "none"));
        app_filter = new HashSet<>(getStringList(intent, Prefs.PREF_APP_FILTER));
        collector_address = getString(intent, Prefs.PREF_COLLECTOR_HOST_KEY,
                getString(intent, Prefs.PREF_COLLECTOR_IP_KEY, "127.0.0.1"));
        collector_port = getInt(intent, Prefs.PREF_COLLECTOR_PORT_KEY, 1234);
        http_server_port = getInt(intent, Prefs.PREF_HTTP_SERVER_PORT, 8080);
        loadProxySettings(intent);
        ip_mode = Prefs.getIPMode(getString(intent, Prefs.PREF_IP_MODE, Prefs.IP_MODE_DEFAULT));
        root_capture = getBool(intent, Prefs.PREF_ROOT_CAPTURE, false);
        capture_interface = getString(intent, Prefs.PREF_CAPTURE_INTERFACE, "@inet");
        pcap_uri = getString(intent, "pcap_uri", "");
        pcap_name = getString(intent, "pcap_name", "");
        snaplen = getInt(intent, Prefs.PREF_SNAPLEN, 0);
        max_pkts_per_flow = getInt(intent, Prefs.PREF_MAX_PKTS_PER_FLOW, 0);
        max_dump_size = getInt(intent, Prefs.PREF_MAX_DUMP_SIZE, 0);
        tls_decryption = getBool(intent, Prefs.PREF_TLS_DECRYPTION_KEY, false);
        full_payload = getBool(intent, Prefs.PREF_FULL_PAYLOAD, false);;
        block_quic_mode = Prefs.getBlockQuicMode(getString(intent, "block_quic", Prefs.BLOCK_QUIC_MODE_DEFAULT));
        auto_block_private_dns = getBool(intent, Prefs.PREF_AUTO_BLOCK_PRIVATE_DNS, true);
        mitmproxy_opts = getString(intent, Prefs.PREF_MITMPROXY_OPTS, "");
        pcapng_format = getBool(intent, Prefs.PREF_PCAPNG_ENABLED, false);
        dump_extensions = getBool(intent, Prefs.PREF_DUMP_EXTENSIONS, false)
                || getBool(intent, "pcapdroid_trailer", false) /* deprecated */;
        sslkeylog_name = getString(intent, "sslkeylog_name", "");
        decryption_rules_json = getDecryptionRulesFromIntent(intent);
        api_capture = true;
    }

    private void loadProxySettings(Intent intent) {
        // the socks5_* extras are deprecated aliases of the generic proxy_* ones
        boolean socks5_enabled = getBool(intent, "socks5_enabled", false);
        proxy_type = Prefs.getProxyType(getString(intent, "proxy_type",
                socks5_enabled ? Prefs.PROXY_TYPE_SOCKS5 : Prefs.PROXY_TYPE_NONE));
        proxy_host = getString(intent, "proxy_host",
                getString(intent, Prefs.PREF_SOCKS5_PROXY_HOST_KEY,
                        getString(intent, Prefs.PREF_SOCKS5_PROXY_IP_KEY, "0.0.0.0")));
        proxy_port = getInt(intent, "proxy_port", getInt(intent, Prefs.PREF_SOCKS5_PROXY_PORT_KEY,
                (proxy_type == Prefs.ProxyType.HTTP) ? 8080 : 1080));

        proxy_udp = (proxy_type == Prefs.ProxyType.SOCKS5) && getBool(intent, "proxy_udp_enabled", false);
        proxy_dns_over_tcp = getBool(intent, "proxy_dns_over_tcp", false);
        proxy_username = getString(intent, "proxy_username", getString(intent, Prefs.PREF_SOCKS5_USERNAME_KEY, ""));
        proxy_password = getString(intent, "proxy_password", getString(intent, Prefs.PREF_SOCKS5_PASSWORD_KEY, ""));
        proxy_mitm_traffic = (proxy_type == Prefs.ProxyType.HTTP) && getBool(intent, "proxy_mitm_traffic", false);
    }

    private String getDecryptionRulesFromIntent(Intent intent){
        String rules = getString(intent, "decryption_rules", "");
        if(rules.isBlank())
            return "";

        return "{\"rules\":" + rules + "}";
    }

    private static String getString(Intent intent, String key, String def_value) {
        String val = intent.getStringExtra(key);
        return (val != null) ? val : def_value;
    }

    // get a integer value from the bundle. The value may be represented as an int or as a string.
    private static int getInt(Intent intent, String key, int def_value) {
        Bundle bundle = intent.getExtras();

        String s = bundle.getString(key);
        if(s != null)
            return Integer.parseInt(s);
        return bundle.getInt(key, def_value);
    }

    // get a boolean value from the bundle. The value may be represented as a bool or as a string.
    private static boolean getBool(Intent intent, String key, boolean def_value) {
        Bundle bundle = intent.getExtras();

        String s = bundle.getString(key);
        if(s != null)
            return Boolean.parseBoolean(s);
        return bundle.getBoolean(key, def_value);
    }

    // get a list of comma-separated strings from the bundle
    private static List<String> getStringList(Intent intent, String key) {
        List<String> rv;

        String s = intent.getStringExtra(key);
        if(s != null) {
            if (s.indexOf(',') < 0) {
                rv = new ArrayList<>();
                rv.add(s);
            } else {
                String[] arr = s.split(",");
                rv = Arrays.asList(arr);
            }
        } else
            rv = new ArrayList<>();

        return rv;
    }

    public boolean useMitmUpstreamProxy() {
        return tls_decryption && proxy_mitm_traffic && (proxy_type == Prefs.ProxyType.HTTP) && !root_capture;
    }

    public boolean readFromPcap() {
        return input_pcap_path != null;
    }
}
