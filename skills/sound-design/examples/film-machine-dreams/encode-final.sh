#!/usr/bin/env bash
# encode-final.sh — frames + final audio -> THE-MACHINE-THAT-DREAMS-IN-SOUND.mp4
set -euo pipefail
cd /home/z/my-project/video-dream

echo "== 1) frames -> h264 (high quality, yuv420p) =="
ffmpeg -y -hide_banner -nostdin -loglevel error \
  -framerate 30 -i frames/frame-%05d.jpg \
  -c:v libx264 -preset slow -crf 17 -pix_fmt yuv420p \
  -movflags +faststart video-only.mp4

echo "== 2) mux with the final soundtrack (aac 192k), exact 180 s =="
ffmpeg -y -hide_banner -nostdin -loglevel error \
  -i video-only.mp4 -i final-audio.wav \
  -c:v copy -c:a aac -b:a 192k -ar 48000 \
  -t 180 -movflags +faststart \
  MACHINE.mp4

echo "== verify =="
ffprobe -v error -show_entries format=duration,size -of default=nw=1 MACHINE.mp4
ffprobe -v error -select_streams v:0 -show_entries stream=width,height,r_frame_rate,codec_name -of default=nw=1 MACHINE.mp4
ffprobe -v error -select_streams a:0 -show_entries stream=codec_name,sample_rate,channels -of default=nw=1 MACHINE.mp4
echo "done"
