PCAPdroid exposes an API for other apps to configure and control the packet capture. This can be used to easily enable packet capture in your app, provided that the PCAPdroid app is also installed into the device.

## The API

The [CaptureCtrl.java](https://github.com/emanuele-f/PCAPdroid/blob/master/app/src/main/java/com/emanuelef/remote_capture/activities/CaptureCtrl.java) activity is the one exposed to allow you to control the PCAPdroid capture via Intents.

The activity can be easily invoked from the cli by running:

```bash
adb shell am start -e action [ACTION] -e api_key [API_KEY] -e [SETTINGS] -n com.emanuelef.remote_capture/.activities.CaptureCtrl
```

where ACTION is one of:
  - `start`: starts the capture with the specified parameters
  - `stop`: stops the capture
  - `get_status`: get the capture status
  - `export_csv`: export the connections to a CSV file, see [Exporting the connections](#exporting-the-connections)

The `api_key` parameter usage is described in the [User Consent section](#user-consent) below.

*Note*: to start the *beta* apk of PCAPdroid (debug build), use the following component name instead (`-n` parameter):

```
com.emanuelef.remote_capture.debug/com.emanuelef.remote_capture.activities.CaptureCtrl
```

The capture parameters are specified via Intent extras, which are discussed below.
For example, you can use the following command to start the capture and write the traffic dump to the PCAP file `Download/PCAPdroid/traffic.pcap`:

```bash
adb shell am start -e action start -e pcap_dump_mode pcap_file -e pcap_name traffic.pcap -n com.emanuelef.remote_capture/.activities.CaptureCtrl
```

A common task is to capture the traffic of a specific app to analyze it into your app. This can be easily accomplished by running PCAPdroid in the
[UDP Exporter mode](https://emanuele-f.github.io/PCAPdroid/dump_modes#24-udp-exporter):

```bash
adb shell am start -e action start -e pcap_dump_mode udp_exporter -e collector_host 127.0.0.1 -e collector_port 5123 -e app_filter org.mozilla.firefox -n com.emanuelef.remote_capture/.activities.CaptureCtrl
```

then your app can listen for UDP packets on port `5123` to handle the Firefox network packets.
Another interesting option is to enable the [dump_extensions](https://emanuele-f.github.io/PCAPdroid/advanced_features#45-pcapdroid-extensions) to be able to get the app UID/name into your app.

The Intent above can also be triggered programmatically from your app:

```java
class YourActivity extends Activity {
  private final ActivityResultLauncher<Intent> captureLauncher =
    registerForActivityResult(new StartActivityForResult(), this::handleCaptureResult);

  void startCapture() {
    Intent intent = new Intent(Intent.ACTION_VIEW);
    intent.setClassName("com.emanuelef.remote_capture", "com.emanuelef.remote_capture.activities.CaptureCtrl");

    intent.putExtra("action", "start");
    intent.putExtra("pcap_dump_mode", "udp_exporter");
    intent.putExtra("collector_host", "127.0.0.1");
    intent.putExtra("collector_port", "5123");
    intent.putExtra("app_filter", "org.mozilla.firefox");

    captureLauncher.launch(intent);
  }

  void handleCaptureResult(final ActivityResult result) {
    if(result.getResultCode() == RESULT_OK) {
      // command executed successfully
    }
  }
}
```

The result code tells if the command succeeded or not. Check out the [PCAPReceiver sample app](https://github.com/emanuele-f/PCAPReceiver) for a working example.

## User Consent

To prevent malicious apps from monitoring/hijacking the device traffic, PCAPdroid will ask for user consent every time a capture is started or stopped, unless a valid `api_key` is provided (see below). If the user denies consent, then the request fails. After an app is granted start permission, subsequent requests from that app (e.g. `stop`) are automatically granted. The consent screen is instead shown when an app tries to stop a capture which it did not start, e.g. a capture started by another app or from the PCAPdroid UI.

From the permission dialog the user can choose to permanently grant or deny the capture permission to an app. The permanently granted/denied permissions can be edited from the `Control Permissions` entry in the PCAPdroid settings.

Applications interfacing with PCAPdroid should use the `startActivityForResult` (or the equivalent `ActivityResultLauncher`) when calling its API, rather than `startActivity`. This ensures that the package name of the calling app can be retrieved via [getCallingPackage](https://developer.android.com/reference/android/app/Activity#getCallingPackage()).

### Local Network Permission

On Android 17+, PCAPdroid requires the `ACCESS_LOCAL_NETWORK` permission to run the capture, otherwise the captured connections towards the devices of the local network would fail.
If the permission has not been granted yet, the user is prompted for it when the `start` action is invoked. This also happens when a valid `api_key` is provided, as the permission
can only be granted by the user. If the user denies it, the `start` action fails.

### API Key

Since PCAPdroid 1.8.6, you can pass an `api_key` parameter in the Intent to authenticate the request without showing the permission prompt. This is useful, in particular, when invoking PCAPdroid from adb or a third-party app which does not support `startActivityForResult`.

You can generate an API key from the hamburger menu of the `Control Permissions` page, in the the PCAPdroid settings. Then set it as an Intent extra:

```
Intent intent = new Intent(Intent.ACTION_VIEW);
intent.setClassName("com.emanuelef.remote_capture", "com.emanuelef.remote_capture.activities.CaptureCtrl");
...
intent.putExtra("api_key", "your_api_key_here");
```

## Capture Settings

As shown above, the capture settings can be specified by using intent extras. The updated list of all the supported parameters is available in
[CaptureSettings.java](https://github.com/emanuele-f/PCAPdroid/blob/master/app/src/main/java/com/emanuelef/remote_capture/model/CaptureSettings.java).

| Parameter               | Type   | Ver | Mode | Value                                                                                                                                 |
|-------------------------|--------|-----|------|---------------------------------------------------------------------------------------------------------------------------------------|
| pcap_dump_mode          | string |     |      | none \| http_server \| udp_exporter \| tcp_exporter \| pcap_file                                                                      |
| app_filter              | string |     |      | package name of the app(s) to capture (73+: comma separated list)                                                                     |
| collector_ip_address    | string |     |      | (deprecated) alias for collector_host                                                                                                 |
| collector_port          | int    |     |      | the UDP port of the collector in tcp/udp_exporter mode                                                                                |
| http_server_port        | int    |     |      | the HTTP server port in http_server mode                                                                                              |
| pcap_uri                | string |     |      | the URI for the PCAP dump in pcap_file mode (overrides pcap_name)                                                                     |
| socks5_enabled          | bool   |     | vpn  | (deprecated) true is an alias for proxy_type=socks5 since version 99                                                                  |
| socks5_proxy_ip_address | string |     | vpn  | (deprecated) alias for proxy_host since version 99                                                                                    |
| socks5_proxy_port       | int    |     | vpn  | (deprecated) alias for proxy_port since version 99                                                                                    |
| root_capture            | bool   |     |      | true to capture packets in root mode, false to use the VPNService                                                                     |
| pcapdroid_trailer       | bool   |     |      | (deprecated) alias for dump_extensions                                                                                                |
| capture_interface       | string |     | root | @inet \| any \| ifname - network interface to use in root mode                                                                        |
| snaplen                 | int    | 43  |      | max size in bytes for each individual packet in the PCAP dump                                                                         |
| max_pkts_per_flow       | int    | 43  |      | only dump the first max_pkts_per_flow packets per flow                                                                                |
| max_dump_size           | int    | 43  |      | max size in bytes for the PCAP dump                                                                                                   |
| tls_decryption          | bool   | 49  | vpn  | true to enable the built-in TLS decryption                                                                                            |
| auto_block_private_dns  | bool   | 51  | vpn  | true to detect and possibly block private DNS to inspect traffic                                                                      |
| ip_mode                 | string | 56  | vpn  | which IP addresses to use for the VPN: ipv4 \| ipv6 \| both                                                                           |
| mitmproxy_opts          | string | 62  |      | additional options to provide to mitmproxy in decryption mode. Values with spaces must be quoted, as in a shell                       |
| pcap_name               | string | 62  |      | write the PCAP to Download/PCAPdroid/*pcap_name* in pcap_file mode                                                                    |
| pcapng_format           | bool   | 62  |      | true to use the PCAPNG dump format*                                                                                                   |
| socks5_username         | string | 64  | vpn  | (deprecated) alias for proxy_username since version 99                                                                                |
| socks5_password         | string | 64  | vpn  | (deprecated) alias for proxy_password since version 99                                                                                |
| block_quic              | string | 73  | vpn  | never \| always \| to_decrypt (matching the decryption whitelist)                                                                     |
| dump_extensions         | bool   | 79  |      | extend the packet dump format with additional metadata                                                                                |
| sslkeylog_name          | bool   | 89  | vpn  | dump the SSLKEYLOGFILE to the /sdcard/Downloads/PCAPDroid directory with the given name                                               |
| decryption_rules        | string | 89  | vpn  | provide decryption rules as json (e.g. [{"type":"APP","value":"com.example.app"},{"type":"IP","value":"1.1.1.1"}])                    |
| full_payload            | bool   | 89  |      | true to dump the full payload of the packets                                                                                          |
| socks5_proxy_host       | string | 90  | vpn  | (deprecated) alias for proxy_host since version 99                                                                                    |
| collector_host          | string | 92  |      | the IP address or hostname of the collector in tcp/udp_exporter mode                                                                  |
| proxy_type              | string | 99  | vpn  | none \| socks5 \| http - redirect the TCP connections to the given proxy type. HTTP proxies must support CONNECT                      |
| proxy_host              | string | 99  | vpn  | the proxy IP address or hostname                                                                                                      |
| proxy_port              | int    | 99  | vpn  | the proxy port. Defaults to 1080 for socks5, 8080 for http                                                                            |
| proxy_username          | string | 99  | vpn  | username for the optional proxy authentication                                                                                        |
| proxy_password          | string | 99  | vpn  | password for the optional proxy authentication                                                                                        |
| proxy_udp_enabled       | bool   | 99  | vpn  | true to also redirect the UDP traffic, including DNS, to the proxy, which must support UDP ASSOCIATE. SOCKS5 only                     |
| proxy_dns_over_tcp      | bool   | 99  | vpn  | true to redirect the UDP DNS queries to the proxy by converting them to TCP                                                           |
| proxy_mitm_traffic      | bool   | 99  | vpn  | true to also use the HTTP proxy for the connections handled by mitmproxy when `tls_decryption` is enabled. HTTP only (experimental)   |

\*: paid feature

The `Ver` column indicates the minimum PCAPdroid version required to use the given parameter. The PCAPdroid version can be queried via the `get_status` action as explained below.
The `Mode` column indicates if the option applies to any mode or only to the VPN or root mode.

*NOTE*: for security reasons, since version 1.5.3 you cannot specify a remote server address in `collector_host` or `proxy_host` (including their deprecated aliases). If you really want to do this, you should first set such a remote address via the PCAPdroid gui and only then invoke the API.

*NOTE*: when `tls_decryption` is enabled, the connections handled by mitmproxy bypass the proxy by default, both with SOCKS5 and HTTP. With an HTTP proxy, set `proxy_mitm_traffic` to proxy them

*NOTE*: since version 1.6.0, the `pcap_uri` behavior is changed as described in the `Dumping PCAP to file` section below

## Query the Capture Status

It is possible to check if the capture is currently running by sending an Intent with the `get_status` action. The response Intent contains the following extras:

| Field               | Type   | Value                                                             |
|---------------------|--------|-------------------------------------------------------------------|
| version_name        | string | the PCAPdroid versionName (e.g. "1.4.5")                          |
| version_code        | int    | the PCAPdroid versionCode, an incremental number for the release  |
| running             | bool   | true if the capture is running                                    |

Other than via the API, the capture may be manually stopped by the user from the PCAPdroid app. In order to be notified when the capture is stopped, you can create a `BroadcastReceiver` and subscribe to the `com.emanuelef.remote_capture.CaptureStatus` action. Here is an example:

```xml
<receiver android:name=".MyBroadcastReceiver"
    android:enabled="true"
    android:exported="true">
    <intent-filter>
        <action android:name="com.emanuelef.remote_capture.CaptureStatus" />
    </intent-filter>
</receiver>
```

To tell PCAPdroid to send the Intent to your receiver, you must specify its class name in the `broadcast_receiver` extra of the start intent:

```java
intent.putExtra("action", "start");
intent.putExtra("broadcast_receiver", "com.emanuelef.pcap_receiver.MyBroadcastReceiver");
...
captureStartLauncher.launch(intent);
```

The receiver will get an intent with the `running` extra set to `false` when the capture is stopped.

## Capture Stats

In the result of the `stop` and `get_status` actions and in the broadcast of `CaptureStatus`, PCAPdroid provides the following capture stats in the form of Intent extras:

| Field               | Type   | Ver |  Value                                                             |
|---------------------|--------|-----|--------------------------------------------------------------------|
| bytes_sent          | long   |  50 | bytes sent (from the device to the Internet)                       |
| bytes_rcvd          | long   |  50 | bytes received (from the Internet to the device)                   |
| bytes_dumped        | long   |  50 | size of the PCAP dump                                              |
| pkts_sent           | int    |  50 | packets sent                                                       |
| pkts_rcvd           | int    |  50 | packets received                                                   |
| pkts_dropped        | int    |  50 | in root mode, number of packets not analyzed and not dumped        |
| ipv6_bytes_sent     | long   |  74 | IPv6 bytes sent (from the device to the Internet)                  |
| ipv6_bytes_recv     | long   |  74 | IPv6 bytes received (from the Internet to the device)              |

## Exporting the connections

Since version 99, the `export_csv` action can be used to export the connections to a CSV file in the `Download/PCAPdroid` directory:

```bash
adb shell am start -e action export_csv -e api_key [API_KEY] -e csv_name connections.csv -n com.emanuelef.remote_capture/.activities.CaptureCtrl
```

The optional `csv_name` parameter specifies the file name, without any path. If not set, a unique name is generated. On success, the result Intent contains the actual file name in the `csv_name` extra. If another file with the same name was already created by PCAPdroid, it is overwritten.

The CSV has the same format as the one exported from the PCAPdroid UI, and it always contains all the connections in memory, regardless of the filters set in the UI. When many connections are captured, the oldest ones are discarded and won't be exported.

The connections can be exported both while the capture is running and after it is stopped, until a new capture is started or PCAPdroid is terminated. If there is no capture data, the action fails.

## Dumping PCAP to file

[Scoped storage](https://developer.android.com/about/versions/11/privacy/storage) restrictions apply to PCAPdroid, which limits in which paths the PCAP file can be stored and how
other apps can access it.

Since version 1.6.0, PCAPdroid dumps the PCAP file to the `Download/PCAPdroid` directory. By using the `pcap_name` parameter, you can get a predictable PCAP file path. The PCAP
file is overwritten if another file with the same `pcap_name` exists.

You can use the `pcap_uri` parameter to write the PCAP file to an arbitrary path. The URI specified in `pcap_uri`, however, is only used as an identifier, it's not the actual file
path. This choice has been made to cope with the scoped storage limitations. This means that, the first time the `pcap_uri` is set and every time it's changed, a file dialog is
displayed to the user to pick the actual file path. On subsequent runs, the same `pcap_uri` identifier can be used to write the selected file without the file dialog to be
presented to the user.
