# London Musical Ticket Machine (Java Swing)

## Run
    javac -encoding UTF-8 -d out src/*.java
    java -cp out MainApp          # run from the project folder so data/ is found
    java -Dfile.encoding=UTF-8 -cp out TestRunner   # console white-box tests

## Files
- data/musicals.csv   musical data (title, venue, genre, duration, adult price, times, closed day)
- data/bookings.csv   created automatically; remembers booked seats between runs
- receipts/           one text receipt per transaction (created automatically)
- Stage 6 innovations: (1) search by name + genre filter, (2) generated poster images and a confirmation sound

## Phoebe (animated guide)
Sprites live in data/images/ (phoebe_front.png, phoebe_side.png, phoebe_back.png). She breathes, hops, turns towards
the cursor when you hover over her, twirls on double-click, turns her back and sulks on errors, and cheers with
sparkles and confetti on a successful booking. Click her for chat; leave the app idle for a tip.

## Interactions
- Seat map: hover to grow and see prices, click to select, double-click to add, click an orange seat to remove it.
- Fields turn green/red as you type; the Book button turns green when the basket, name and email are all valid.
- Problems are shown in Phoebe's red speech bubble (with a window shake and buzz) instead of pop-up dialogs.

## Theme
Dark blue-grey store look (SteamTheme, SteamButton, SteamScrollBarUI, SteamComboBoxUI): top nav bar with cart total,
library-style musical list, tag chips, green "Add to basket" button, themed receipt and schedule dialogs.

## Interaction guide
- Seat map: hover glows the row and column; click selects; double-click adds; drag a box over seats to add several;
  click a green seat to remove it; arrow keys move, Enter/Space chooses (click the map first).
- Ticket type switch slides between Adult / Senior / Student (keys 1, 2, 3 when not typing).
- Best seats: choose how many with - / +, then press the button (or the B key): it adds the best block together.
- Tickets fly into the cart in the header. Ctrl+F searches, Esc clears the text box you are in.
- Phoebe watches the seat map, giggles when clicked, twirls when double-clicked, sulks on errors, cheers on bookings.
- Narrow windows hide the poster and shorten labels so nothing overlaps.

## Sound
Phoebe's voice files are in data/sounds/ (see data/sounds/README.txt for what plays when, and how to add more
variants). Any scenario without a file falls back to a built-in synthesised sound.

## Phoebe's animations
Reactions: hop, twirl, cheer, sulk (back turned), watching the seat map, turning to the cursor.
Idle life: sway, look around, peek, stretch, bounce, stroll side to side, and falling asleep after about 75 s
(she wakes with a start when you move). Emotes: hearts, music notes, !, ?, sweat drop, sleepy Z's.
