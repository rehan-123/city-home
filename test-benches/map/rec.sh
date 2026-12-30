cd /home/claude/city; export EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1 JAVA_TOOL_OPTIONS= _JAVA_OPTIONS=
seg(){ rm -f /tmp/r$1.fifo; mkfifo /tmp/r$1.fifo; ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s 1280x720 -r 30 -i /tmp/r$1.fifo -c:v libx264rgb -qp 0 -preset ultrafast /tmp/r$1.mkv & java -Djava.awt.headless=true -Xmx1500m -cp /tmp/mk Walk /tmp/r$1.fifo $2 $3 > /tmp/r$1.log 2>&1; wait; }
seg 0 0 31 & seg 1 31 54 & wait
printf "file /tmp/r0.mkv\nfile /tmp/r1.mkv\n" > /tmp/r.txt
ffmpeg -v error -y -f concat -safe 0 -i /tmp/r.txt -vf "scale=out_color_matrix=bt709:out_range=tv,format=yuv420p" -c:v libx264 -preset slow -crf 20 -colorspace bt709 -color_primaries bt709 -color_trc bt709 -movflags +faststart /tmp/walk.mp4 && echo DONE > /tmp/rec.done
