TARGET=/product/app/MiuixEditor/MiuixEditor.apk
# Compatibility follows the editor bytes, not the firmware build number.
ORIGINAL_SHA=16cd2f078ac58c79be684ed210049dfad9fe59db681cb2ef66c0e50220ab3a29
BB=/data/adb/ksu/bin/busybox
for candidate in \
    /data/adb/ksu/bin/busybox \
    /data/adb/magisk/busybox \
    /data/adb/ap/bin/busybox
do
    if [ -x "$candidate" ]; then
        BB=$candidate
        break
    fi
done

UPDATED_SHA=3f06a7fd829fd071c7c525e4ce2e9659afd8bed3a375fcd32c5d5e7b3c6b414a
# Select the offset table only after identifying the original APK.
select_editor() {
    case "$1" in
        "$ORIGINAL_SHA") OFFSETS=offsets.txt ;;
        "$UPDATED_SHA") OFFSETS=offsets-v37b.txt ;;
        *) return 1 ;;
    esac
    STOCK_SHA=$1
}
