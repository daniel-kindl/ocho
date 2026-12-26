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
(at most 500 characters) with a release, and the texts below. See docs/PUBLISHING.md. The
app icon, the title and the short description are changed by hand in Play Console. "npm run images" in website/ renders them
and the feature graphic from the captures in docs/images/captures.

Texts
-----
description.txt    the full description, at most 4000 characters
video.txt          the YouTube link of the store video, without extra parameters

A release overwrites what Play Console has for these two, so change them here.

Video
-----
The video must be public or unlisted, embeddable and without ads.
ocho-store-preview.mp4 is generated separately because Play Console accepts
the video through a public or unlisted YouTube URL rather than a local upload.
