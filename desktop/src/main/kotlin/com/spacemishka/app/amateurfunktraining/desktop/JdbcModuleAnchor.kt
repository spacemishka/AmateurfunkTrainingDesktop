package com.spacemishka.app.amateurfunktraining.desktop

/**
 * Anchor for the Java module system.
 *
 * sqlite-jdbc reaches `java.sql.DriverManager` reflectively, so the Compose plugin's jdeps-based
 * runtime detection (compose.desktop.application createRuntimeImage) never adds `java.sql` to the
 * jlink image. The packaged app then dies at startup with
 * `java.lang.NoClassDefFoundError: java/sql/DriverManager` while `:desktop:run` works fine,
 * because the dev run uses the full JDK.
 *
 * A direct (non-reflective) reference here makes the dependency visible to jdeps, so `java.sql`
 * ends up in the packaged runtime image. `ensure()` is also called from `Main.kt` so the class is
 * loaded eagerly at startup.
 */
internal object JdbcModuleAnchor {
    private val driverManagerClass: Class<*> = java.sql.DriverManager::class.java

    fun ensure(): Class<*> = driverManagerClass
}
