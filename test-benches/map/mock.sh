cd /home/claude/city; export JAVA_TOOL_OPTIONS= _JAVA_OPTIONS=; mkdir -p /tmp/mk
P=src/com/rehan/cityhome; javac -nowarn -d /tmp/mk /home/claude/map/shim/android/opengl/GLES20.java $P/{Svg,G,Ui,Theme,Stage,Trip,Metal,Cut,Ear,Vt,World,Guide,Pilot,Tint}.java /home/claude/map/t/{Pic,Mapper}.java test/{Shot,Mock,Demo,Walk}.java 2>&1 | grep -v Picked | grep -v zzz
EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1 java -Djava.awt.headless=true -Xmx1500m ${KN--Dknobs=1} -cp /tmp/mk ${1:-Mock} "${@:2}" 2>&1 | grep -v Picked | grep -v zzz
