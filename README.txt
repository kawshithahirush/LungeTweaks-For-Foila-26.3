SpearSwapFolia 1.0.0 (source)
-----------------------------
One free no-cooldown spear jab per hotbar swipe, so Lunge is ready right away.
Written to run on Folia / Storia (folia-supported: true).

BUILD (needs JDK 21 or newer; your server uses Java 25, so that works too)
1. Copy your server jar (for example folia-26.3.jar or the Storia jar) next to this folder.
2. ./build.sh folia-26.3.jar
3. Put SpearSwapFolia-1.0.0.jar into the server's plugins folder and restart
   (do not use PlugManX on Folia).

USE
- /spearswap toggle  : turn on/off (permission spearswap.use, default op)
- /spearswap reload  : reload config.yml

NOTES
- Lunge's vanilla rules still apply: hunger above 6, not in water, not riding or gliding, jab only.
- This does NOT let you spam Lunge. It gives one ready jab per swipe.
- NOT TESTED on Storia 26.3. If the build fails on Attribute.ATTACK_SPEED or
  AttributeModifier, the API names changed; tell me the error and I will fix it.
- If Lunge does not dash, raise disarm-delay-ticks to 3 or 4 in config.yml.
- If your anticheat (Void) flags it, you may need to give yourself its bypass permission.
