PHOEBE'S VOICE FILES (WAV only)

Current files were made from phoebe-chupi.mp3 (kept in source/). The clip had three natural parts, so it was split:
  hello.wav   first phrase                      -> greeting when the app opens
  giggle.wav  short last sound                  -> when you click Phoebe
  wake.wav    short last sound                  -> when she wakes up from sleeping
  cheer.wav   second phrase, slightly higher    -> successful booking / 4 tickets
  twirl.wav   second phrase, higher             -> double-click twirl
  oops.wav    first phrase, lower and slower    -> errors (she sulks)

MORE VERSIONS: add files named <scenario>.wav, or several numbered variants
(giggle_1.wav, giggle_2.wav, giggle_3.wav ...). One is picked at random each time.
Scenarios: hello, hop, cheer, oops, twirl, giggle, wake
Interface sounds (also replaceable): blip, chime, buzz, fanfare
If a scenario has no file, a built-in synthesised sound plays instead.

Java cannot play MP3. Convert first, for example:  ffmpeg -i input.mp3 -ac 1 -ar 44100 name.wav
(or send the files to Claude and ask for them to be converted and mapped).
Only use audio you have the right to use, and credit the source in your report.
