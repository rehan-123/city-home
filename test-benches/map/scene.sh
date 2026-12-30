cd /home/claude/map; export JAVA_TOOL_OPTIONS= _JAVA_OPTIONS=; rm -rf /tmp/sc; mkdir -p /tmp/sc; P=/home/claude/city/src/com/rehan/cityhome
javac -nowarn -d /tmp/sc $(find fk -name '*.java') $P/{Ear,Vt,World,Guide,Pilot,Tiles,Scene,Cover}.java 2>&1 | grep -v -E "Picked|Note" | head -30
EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1 java -Xmx400m -cp /tmp/sc com.rehan.cityhome.SceneTest 2>&1 | grep -v Picked | head -60
