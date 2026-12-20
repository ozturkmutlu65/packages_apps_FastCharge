# Runs once, when the module is installed.
#
# Android keeps the parsed system apps in /data/system/package_cache, keyed by path and
# modification time. The ROM's FastCharge has the same path and the same build-time date
# (2009-01-01) as the files in the zip, so Android would keep using the old app: give the
# files a new time and drop the cache.
find "$MODPATH/system" -type f | while read -r f; do touch "$f"; done
rm -rf /data/system/package_cache/*

# Hide the ROM's oat folder: it was compiled for the old APK
touch "$MODPATH/system/system_ext/priv-app/FastCharge/.replace"

set_perm "$MODPATH/service.sh" 0 0 0755
