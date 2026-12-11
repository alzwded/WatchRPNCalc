#!/bin/bash
set -e

# Configuration
INPUT_IMAGE="${1:-icon.svg}"
OUTPUT_DIR="app/src/main/res"
declare -a BASE_NAMES=("ic_launcher" "ic_launcher_round" "ic_launcher_foreground_image")

if [ ! -f "$INPUT_IMAGE" ]; then
    echo "Usage: ./.scripts/generate_icons.sh <path_to_high_res_image_or_svg>"
    echo "Error: File '$INPUT_IMAGE' not found."
    exit 1
fi

declare -A RESOLUTIONS=(
    ["mipmap-mdpi"]="48:48"
    ["mipmap-hdpi"]="72:72"
    ["mipmap-xhdpi"]="96:96"
    ["mipmap-xxhdpi"]="144:144"
    ["mipmap-xxxhdpi"]="192:192"
)

echo "Generating icons from $INPUT_IMAGE..."

for DIR in "${!RESOLUTIONS[@]}"; do
    SIZE=${RESOLUTIONS[$DIR]}
    WIDTH=${SIZE%:*}
    HEIGHT=${SIZE#*:}
    TARGET_DIR="$OUTPUT_DIR/$DIR"
    mkdir -p "$TARGET_DIR"
    echo "Generating ${WIDTH}x${HEIGHT} icon for $DIR..."
    for BASE_NAME in "${BASE_NAMES[@]}"; do
        ffmpeg -i "$INPUT_IMAGE" -vf "scale=${WIDTH}:${HEIGHT}:flags=lanczos" -lossless 1 "$TARGET_DIR/${BASE_NAME}.webp" -y > /dev/null 2>&1
    done
done

echo "Done! Generated adaptive icons in $OUTPUT_DIR/drawable and mipmap WebP icons in $OUTPUT_DIR/mipmap-*."
