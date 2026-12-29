# Privacy and device access

Filmex requires no Filmex account. Favorites, lists, search history, watch progress, player preferences and download metadata are stored locally. Video downloads and image caches occupy device storage. Clear search history in Search, remove files in Downloads, or clear app storage in Android settings. Clearing storage loses local data. Android backup may transfer preferences and selected settings. Search history, playback checkpoints and the offline index are excluded by the backup rules.

Catalogue and search requests send queries and filters to the configured providers. Posters, previews, playback and downloads contact media hosts. Legacy video links on dlserver9090.info and dlserver8080.info may be unencrypted. These services can see IP address, requested paths and timing. Checking for updates contacts GitHub. External players and download clients receive the selected media URL when requested. Their data policies apply.

Internet and network state support requests and connectivity checks. Notifications and data-sync foreground services support ongoing downloads. WorkManager may schedule work after reboot and hold wake locks during transfers. Filmex does not request contacts, SMS, call logs, camera, microphone, location, accessibility or all-files access.
