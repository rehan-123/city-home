cd /home/claude/map; mkdir -p out cls; export JAVA_TOOL_OPTIONS= _JAVA_OPTIONS=
javac -nowarn -d cls shim/android/opengl/GLES20.java /home/claude/city/src/com/rehan/cityhome/{Ear,Vt,World,Guide,Pilot,Tint,Tiles,Cover}.java t/*.java 2>&1 | grep -v Picked | head -30
EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1 java -Djava.awt.headless=true -Xmx900m -cp cls com.rehan.cityhome.${1:-Pic} "${@:2}" 2>&1 | grep -v Picked | head -30
