# Extension setup

Ambient Noise supports the original 320kbps and lossless services through Music settings → Extensions. These are separate hosted services; they are not embedded servers in the APK.

Deploy the pinned source under upstream/320kbps-extension or upstream/lossless-extension to a host you control. Enter its HTTPS base URL in Extensions, then enable the source. The lossless service requires its signing secret. Never put that secret in the Android app or GitHub source.

For local development, run npm install and npm run sources:dev in this repository. The computer's 127.0.0.1 address is not reachable as the same host from the phone; use a reachable server deployment for phone testing.

Music Together's bundled community server is operated by its existing community, not by Aslns. Custom room-server addresses remain supported. Original source licenses and contributor credits are preserved in upstream/ and LICENSES/.
