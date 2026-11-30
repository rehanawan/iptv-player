# R8 is enabled for release builds (see app/build.gradle.kts).
# OkHttp, Media3, Coil, kotlinx.serialization and Compose ship their own consumer rules,
# and this app uses no reflection or @Serializable classes, so no extra rules are needed.
# If something only breaks in the release build, add a -keep rule for it here.
