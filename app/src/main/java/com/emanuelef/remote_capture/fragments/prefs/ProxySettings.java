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
 * Copyright 2023-26 - Emanuele Faranda
 */

package com.emanuelef.remote_capture.fragments.prefs;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.preference.DropDownPreference;
import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.SwitchPreference;

import com.emanuelef.remote_capture.R;
import com.emanuelef.remote_capture.Utils;
import com.emanuelef.remote_capture.model.Prefs;

import java.util.Objects;

public class ProxySettings extends SettingsSubFragment {
    private EditTextPreference mSocks5Host;
    private EditTextPreference mSocks5Port;
    private EditTextPreference mSocks5Username;
    private EditTextPreference mSocks5Password;
    private EditTextPreference mHttpHost;
    private EditTextPreference mHttpPort;
    private EditTextPreference mHttpUsername;
    private EditTextPreference mHttpPassword;
    private DropDownPreference mProxyType;
    private SwitchPreference mSocks5AuthEnabled;
    private SwitchPreference mSocks5Udp;
    private SwitchPreference mSocks5DnsOverTcp;
    private SwitchPreference mHttpAuthEnabled;
    private SwitchPreference mHttpDnsOverTcp;
    private SwitchPreference mHttpProxyMitmTraffic;
    private Preference mSystemDnsWarning;
    private Preference mMitmBypassWarning;
    private Preference mHttpNote;

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.proxy_preferences, rootKey);

        mSocks5Host = setupHostPref(Prefs.PREF_SOCKS5_PROXY_IP_KEY);
        mSocks5Port = setupPortPref(Prefs.PREF_SOCKS5_PROXY_PORT_KEY);
        mSocks5Udp = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_UDP_ENABLED_KEY));
        mSocks5DnsOverTcp = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_DNS_OVER_TCP_KEY));
        mSocks5AuthEnabled = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_AUTH_ENABLED_KEY));
        mSocks5Username = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_USERNAME_KEY));
        mSocks5Password = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_PASSWORD_KEY));

        mHttpNote = Objects.requireNonNull(findPreference("http_proxy_note"));
        mHttpHost = setupHostPref(Prefs.PREF_HTTP_PROXY_HOST_KEY);
        mHttpPort = setupPortPref(Prefs.PREF_HTTP_PROXY_PORT_KEY);
        mHttpDnsOverTcp = Objects.requireNonNull(findPreference(Prefs.PREF_HTTP_PROXY_DNS_OVER_TCP_KEY));
        mHttpAuthEnabled = Objects.requireNonNull(findPreference(Prefs.PREF_HTTP_PROXY_AUTH_ENABLED_KEY));
        mHttpUsername = Objects.requireNonNull(findPreference(Prefs.PREF_HTTP_PROXY_USERNAME_KEY));
        mHttpUsername.setOnPreferenceChangeListener((preference, newValue) -> Utils.validateHttpUsername(newValue.toString()));
        mHttpPassword = Objects.requireNonNull(findPreference(Prefs.PREF_HTTP_PROXY_PASSWORD_KEY));
        mHttpProxyMitmTraffic = Objects.requireNonNull(findPreference(Prefs.PREF_HTTP_PROXY_MITM_TRAFFIC_KEY));

        mProxyType = Objects.requireNonNull(findPreference(Prefs.PREF_PROXY_TYPE_KEY));
        mSystemDnsWarning = Objects.requireNonNull(findPreference("dns_settings"));
        mSystemDnsWarning.setSummary(getString(R.string.proxy_system_dns_warning, getString(R.string.use_system_dns)));
        addWarningIcon(mSystemDnsWarning);
        mMitmBypassWarning = Objects.requireNonNull(findPreference("proxy_mitm_bypass_warning"));
        addWarningIcon(mMitmBypassWarning);

        mProxyType.setOnPreferenceChangeListener((preference, newValue) -> {
            refreshVisibility(Prefs.getProxyType(newValue.toString()));
            return true;
        });
        mSocks5Udp.setOnPreferenceChangeListener((preference, newValue) -> {
            refreshVisibility(Prefs.ProxyType.SOCKS5, (boolean) newValue, mSocks5DnsOverTcp.isChecked(), mSocks5AuthEnabled.isChecked());
            return true;
        });
        mSocks5DnsOverTcp.setOnPreferenceChangeListener((preference, newValue) -> {
            refreshVisibility(Prefs.ProxyType.SOCKS5, mSocks5Udp.isChecked(), (boolean) newValue, mSocks5AuthEnabled.isChecked());
            return true;
        });
        mSocks5AuthEnabled.setOnPreferenceChangeListener((preference, newValue) -> {
            refreshVisibility(Prefs.ProxyType.SOCKS5, mSocks5Udp.isChecked(), mSocks5DnsOverTcp.isChecked(), (boolean) newValue);
            return true;
        });
        mHttpDnsOverTcp.setOnPreferenceChangeListener((preference, newValue) -> {
            refreshVisibility(Prefs.ProxyType.HTTP, false, (boolean) newValue, mHttpAuthEnabled.isChecked());
            return true;
        });
        mHttpAuthEnabled.setOnPreferenceChangeListener((preference, newValue) -> {
            refreshVisibility(Prefs.ProxyType.HTTP, false, mHttpDnsOverTcp.isChecked(), (boolean) newValue);
            return true;
        });
        mHttpProxyMitmTraffic.setOnPreferenceChangeListener((preference, newValue) -> {
            refreshMitmVisibility(Prefs.ProxyType.HTTP, (boolean) newValue);
            return true;
        });
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        // must run before super binds the list, otherwise the change is animated
        refreshVisibility(Prefs.getProxyType(mProxyType.getValue()));

        super.onViewCreated(view, savedInstanceState);
    }

    private EditTextPreference setupHostPref(String key) {
        EditTextPreference pref = Objects.requireNonNull(findPreference(key));
        pref.setOnPreferenceChangeListener((preference, newValue) -> Utils.validateHost(newValue.toString()));
        pref.setOnBindEditTextListener(editText -> editText.setInputType(InputType.TYPE_TEXT_VARIATION_URI));
        return pref;
    }

    private EditTextPreference setupPortPref(String key) {
        EditTextPreference pref = Objects.requireNonNull(findPreference(key));
        pref.setOnBindEditTextListener(editText -> editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED));
        pref.setOnPreferenceChangeListener((preference, newValue) -> Utils.validatePort(newValue.toString()));
        return pref;
    }

    private void addWarningIcon(Preference pref) {
        Drawable warningIcon = Objects.requireNonNull(ContextCompat.getDrawable(requireContext(), R.drawable.ic_exclamation_triangle_solid)).mutate();
        warningIcon.setTint(ContextCompat.getColor(requireContext(), R.color.warning));

        int iconHeight = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14, getResources().getDisplayMetrics());
        int iconWidth = iconHeight * warningIcon.getIntrinsicWidth() / warningIcon.getIntrinsicHeight();
        warningIcon.setBounds(0, 0, iconWidth, iconHeight);

        SpannableStringBuilder warningTitle = new SpannableStringBuilder("  ").append(pref.getTitle());
        warningTitle.setSpan(new ImageSpan(warningIcon, ImageSpan.ALIGN_BASELINE), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        pref.setTitle(warningTitle);
    }

    private void refreshVisibility(Prefs.ProxyType proxy_type) {
        if (proxy_type == Prefs.ProxyType.HTTP)
            refreshVisibility(proxy_type, false, mHttpDnsOverTcp.isChecked(), mHttpAuthEnabled.isChecked());
        else
            refreshVisibility(proxy_type, mSocks5Udp.isChecked(), mSocks5DnsOverTcp.isChecked(), mSocks5AuthEnabled.isChecked());
    }

    // udp_enabled, dns_over_tcp and auth_enabled refer to the selected proxy type
    private void refreshVisibility(Prefs.ProxyType proxy_type, boolean udp_enabled, boolean dns_over_tcp, boolean auth_enabled) {
        boolean system_dns = Prefs.useSystemDns(Objects.requireNonNull(getPreferenceManager().getSharedPreferences()));
        boolean dns_redirected = udp_enabled || dns_over_tcp;
        boolean show_socks5 = (proxy_type == Prefs.ProxyType.SOCKS5);
        boolean show_http = (proxy_type == Prefs.ProxyType.HTTP);

        mSystemDnsWarning.setVisible((show_socks5 || show_http) && dns_redirected && system_dns);

        mSocks5Host.setVisible(show_socks5);
        mSocks5Port.setVisible(show_socks5);
        mSocks5Udp.setVisible(show_socks5);
        mSocks5DnsOverTcp.setVisible(show_socks5);
        mSocks5AuthEnabled.setVisible(show_socks5);
        mSocks5Username.setVisible(show_socks5 && auth_enabled);
        mSocks5Password.setVisible(show_socks5 && auth_enabled);

        mHttpNote.setVisible(show_http);
        mHttpHost.setVisible(show_http);
        mHttpPort.setVisible(show_http);
        mHttpDnsOverTcp.setVisible(show_http);
        mHttpAuthEnabled.setVisible(show_http);
        mHttpUsername.setVisible(show_http && auth_enabled);
        mHttpPassword.setVisible(show_http && auth_enabled);

        refreshMitmVisibility(proxy_type, mHttpProxyMitmTraffic.isChecked());
    }

    private void refreshMitmVisibility(Prefs.ProxyType proxy_type, boolean http_mitm_traffic) {
        boolean tls_decryption = Prefs.getTlsDecryptionEnabled(Objects.requireNonNull(getPreferenceManager().getSharedPreferences()));
        boolean show_socks5 = (proxy_type == Prefs.ProxyType.SOCKS5);
        boolean show_http = (proxy_type == Prefs.ProxyType.HTTP);

        mHttpProxyMitmTraffic.setVisible(show_http && tls_decryption);
        mMitmBypassWarning.setVisible(tls_decryption && (show_socks5 || (show_http && !http_mitm_traffic)));
    }
}
