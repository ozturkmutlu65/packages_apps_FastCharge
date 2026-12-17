#!/system/bin/sh
# Gives the app's group write access to the charge limit node. The owner stays as it is, so
# the thermal service and the health HAL keep working.
NODE=/sys/class/power_supply/battery/charge_control_limit
PKG=com.android.fastcharge

[ -e "$NODE" ] || exit 0

# The UID is known once the package manager is up
i=0
while [ $i -lt 120 ]; do
    uid=$(pm list packages -U "$PKG" 2>/dev/null | sed -n "s/^package:$PKG uid:\([0-9]*\).*/\1/p")
    [ -n "$uid" ] && break
    i=$((i + 1))
    sleep 1
done
[ -n "$uid" ] || exit 1

chgrp "$uid" "$NODE"
chmod 0664 "$NODE"
