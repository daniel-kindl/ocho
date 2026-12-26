OCHO PLAY STORE ASSETS

Required uploads
----------------
ocho-app-icon-512.png              512 x 512 PNG
ocho-feature-graphic-1024x500.png  1024 x 500 PNG

Screenshots
-----------
Phone:             screenshot-01-work.png to screenshot-06-done.png, 1080 x 1920 PNG
7-inch tablet:     tablet-7-home.png, tablet-7-setup.png, tablet-7-work.png
10-inch tablet:    tablet-10-home.png, tablet-10-setup.png, tablet-10-work.png

The "Play release" workflow uploads them, the feature graphic and release-notes.txt
(at most 500 characters) with a release, and the first two texts below. See docs/PUBLISHING.md. The
app icon, the title and the short description are changed by hand in Play Console. "npm run images" in website/ renders them
and the feature graphic from the captures in docs/images/captures.

Texts
-----
description.txt        the full description, at most 4000 characters
video.txt              the YouTube link of the store video, without extra parameters
title.txt              the title, at most 30 characters
short-description.txt  the short description, at most 80 characters

A release overwrites what Play Console has for the first two, so change them here. It does not
send the title and the short description: after a change here, paste them into Play Console.

People find the app with the words in these texts. Use each search word where it reads
naturally, and do not list or repeat them: Google Play rejects that. "Free" and "No ads" are
not allowed in the title. Prices, offers and rankings are not allowed in any of the texts.

Video
-----
The video must be public or unlisted, embeddable and without ads. The file is not in this
repository: Google Play takes a YouTube link, not an upload.
