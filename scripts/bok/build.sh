#!/bin/sh
set -eu

pandoc=$1
if ! command -v "$pandoc" >/dev/null 2>&1; then
    printf '%s\n' 'Pandoc が見つかりません。Pandoc 3.11 以降を用意してください。' >&2
    exit 1
fi

set --
for source in data_science_bok/*.md; do
    if [ -f "$source" ] && [ ! -L "$source" ]; then
        set -- "$@" "$source"
    fi
done

site=target/bok-site
lock=target/.bok-site.lock
mkdir -p target
stage=$(mktemp -d target/.bok-site.XXXXXXXX)
trap 'rm -rf "$stage"' EXIT
trap 'exit 1' HUP INT TERM

mkdir "$stage/site"
"$pandoc" lua scripts/bok/render.lua "$stage/site" "$@"
cp scripts/bok/bok.css scripts/bok/overview.css scripts/bok/overview.js "$stage/site/"

if ! mkdir "$lock"; then
    printf '%s\n' '生成結果を配置できません。別の make bok が実行中の場合は完了後に再実行してください。' >&2
    exit 1
fi

cleanup() {
    if [ -d "$stage/previous" ] && [ ! -e "$site" ]; then
        if ! mv "$stage/previous" "$site"; then
            printf '%s\n' "直前の生成結果を $stage/previous に保存しました。" >&2
            rmdir "$lock"
            return 1
        fi
    fi
    rmdir "$lock"
    rm -rf "$stage"
}
trap cleanup EXIT

if [ -L "$site" ] || { [ -e "$site" ] && [ ! -d "$site" ]; }; then
    printf '%s\n' "出力先が通常のディレクトリではありません: $site" >&2
    exit 1
fi
if [ -d "$site" ]; then
    mv "$site" "$stage/previous"
fi
mv "$stage/site" "$site"
printf '\n%s をブラウザで開いてください。\n' "$site/index.html"
