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
import android.os.Bundle;
import android.text.InputType;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.SwitchPreference;

import com.emanuelef.remote_capture.R;
import com.emanuelef.remote_capture.Utils;
import com.emanuelef.remote_capture.model.Prefs;

import java.util.Objects;

public class Socks5Settings extends SettingsSubFragment {
    private EditTextPreference mProxyHost;
    private EditTextPreference mProxyPort;
    private EditTextPreference mUsername;
    private EditTextPreference mPassword;
    private SwitchPreference mSocks5Enabled;
    private SwitchPreference mSocks5AuthEnabled;
    private SwitchPreference mSocks5Udp;
    private SwitchPreference mSocks5DnsOverTcp;
    private Preference mSystemDnsWarning;

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.socks5_preferences, rootKey);

        /* SOCKS5 Proxy IP validation */
        mProxyHost = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_PROXY_IP_KEY));
        mProxyHost.setOnPreferenceChangeListener((preference, newValue) -> Utils.validateHost(newValue.toString()));
        mProxyHost.setOnBindEditTextListener(editText -> editText.setInputType(InputType.TYPE_TEXT_VARIATION_URI));

        /* SOCKS5 Proxy port validation */
        mProxyPort = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_PROXY_PORT_KEY));
        mProxyPort.setOnBindEditTextListener(editText -> editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED));
        mProxyPort.setOnPreferenceChangeListener((preference, newValue) -> Utils.validatePort(newValue.toString()));

        mSocks5Udp = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_UDP_ENABLED_KEY));
        mSocks5DnsOverTcp = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_DNS_OVER_TCP_KEY));
        mSystemDnsWarning = Objects.requireNonNull(findPreference("dns_settings"));
        mSystemDnsWarning.setSummary(getString(R.string.socks5_system_dns_warning, getString(R.string.use_system_dns)));
        mUsername = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_USERNAME_KEY));
        mPassword = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_PASSWORD_KEY));
        mSocks5Enabled = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_ENABLED_KEY));
        mSocks5AuthEnabled = Objects.requireNonNull(findPreference(Prefs.PREF_SOCKS5_AUTH_ENABLED_KEY));

        mSocks5Enabled.setOnPreferenceChangeListener((preference, newValue) -> {
            toggleVisisiblity((boolean) newValue, mSocks5AuthEnabled.isChecked());
            toggleSystemDnsWarning((boolean) newValue, mSocks5Udp.isChecked(), mSocks5DnsOverTcp.isChecked());
            return true;
        });
        mSocks5Udp.setOnPreferenceChangeListener((preference, newValue) -> {
            toggleSystemDnsWarning(mSocks5Enabled.isChecked(), (boolean) newValue, mSocks5DnsOverTcp.isChecked());
            return true;
        });
        mSocks5DnsOverTcp.setOnPreferenceChangeListener((preference, newValue) -> {
            toggleSystemDnsWarning(mSocks5Enabled.isChecked(), mSocks5Udp.isChecked(), (boolean) newValue);
            return true;
        });
        mSocks5AuthEnabled.setOnPreferenceChangeListener((preference, newValue) -> {
            toggleVisisiblity(mSocks5Enabled.isChecked(), (boolean) newValue);
            return true;
        });

        toggleVisisiblity(mSocks5Enabled.isChecked(), mSocks5AuthEnabled.isChecked());
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        // must run before super binds the list, otherwise the change is animated
        toggleSystemDnsWarning(mSocks5Enabled.isChecked(), mSocks5Udp.isChecked(), mSocks5DnsOverTcp.isChecked());

        super.onViewCreated(view, savedInstanceState);
    }

    private void toggleVisisiblity(boolean socks5_enabled, boolean auth_enabled) {
        mProxyHost.setVisible(socks5_enabled);
        mProxyPort.setVisible(socks5_enabled);
        mSocks5Udp.setVisible(socks5_enabled);
        mSocks5DnsOverTcp.setVisible(socks5_enabled);
        mSocks5AuthEnabled.setVisible(socks5_enabled);

        mUsername.setVisible(socks5_enabled && auth_enabled);
        mPassword.setVisible(socks5_enabled && auth_enabled);
    }

    private void toggleSystemDnsWarning(boolean socks5_enabled, boolean udp_enabled, boolean dns_over_tcp) {
        boolean system_dns = Prefs.useSystemDns(Objects.requireNonNull(getPreferenceManager().getSharedPreferences()));
        mSystemDnsWarning.setVisible(socks5_enabled && (udp_enabled || dns_over_tcp) && system_dns);
    }
}
