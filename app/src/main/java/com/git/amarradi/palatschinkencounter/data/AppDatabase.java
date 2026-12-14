package com.git.amarradi.palatschinkencounter.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

/**
 * The Room database with the countdowns and the pancake counter.
 *
 * <p>Where the data comes from on an update:
 * <ul>
 *     <li>up to 2.2 everything was in the shared preferences: it is imported when the database
 *     is created ({@link LegacyPreferences});</li>
 *     <li>2.2.x kept the countdowns in a plain SQLite database of the same file name (version 1)
 *     and the counter in the shared preferences: {@link #migration1To2} rebuilds the table the
 *     way Room expects it and imports the counter;</li>
 *     <li>version 3 adds the count-up mode ({@link #MIGRATION_2_3}).</li>
 * </ul>
 * The old keys are removed from the shared preferences only once the database has been opened,
 * i.e. after the import has been committed. There is no destructive fallback: without a
 * migration, Room fails rather than deleting anything.
 */
@Database(entities = {CountdownEntity.class, PancakeCounter.class}, version = 3)
abstract class AppDatabase extends RoomDatabase {

    /** The file name of the former SQLite database, kept so that version 1 is migrated. */
    static final String NAME = "countdowns.db";

    abstract CountdownDao countdowns();

    abstract PancakeCounterDao pancakeCounter();

    private static AppDatabase instance;
    private static Context instanceContext;

    /** One database per application, so there is only one connection. */
    static synchronized AppDatabase get(Context context) {
        Context app = context.getApplicationContext();
        // A new application (e.g. in tests) gets a fresh database for its own files.
        if (instance == null || instanceContext != app) {
            if (instance != null) {
                instance.close();
            }
            instance = build(app);
            instanceContext = app;
        }
        return instance;
    }

    private static AppDatabase build(Context app) {
        return Room.databaseBuilder(app, AppDatabase.class, NAME)
                .addMigrations(migration1To2(app), MIGRATION_2_3)
                .addCallback(new Callback() {
                    @Override
                    public void onCreate(@NonNull SupportSQLiteDatabase db) {
                        LegacyPreferences.importCountdowns(app, db);
                        LegacyPreferences.importCounter(app, db);
                    }

                    @Override
                    public void onOpen(@NonNull SupportSQLiteDatabase db) {
                        LegacyPreferences.remove(app);
                    }
                })
                // The few rows are read and written on the main thread, as before with SQLite.
                .allowMainThreadQueries()
                .build();
    }

    /**
     * The table of the former SQLite database had a nullable id and a differently written schema,
     * so it is copied into one created exactly as Room creates it. The counter moves in from the
     * shared preferences.
     */
    static Migration migration1To2(Context app) {
        return new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `countdowns_new` (`id` INTEGER NOT NULL, "
                    + "`title` TEXT NOT NULL, `target` TEXT NOT NULL, `created` TEXT NOT NULL, "
                    + "`time_set` INTEGER NOT NULL DEFAULT 1, `color` TEXT NOT NULL DEFAULT '', "
                    + "`collapsed` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`))");
            db.execSQL("INSERT INTO `countdowns_new` "
                    + "(`id`, `title`, `target`, `created`, `time_set`, `color`, `collapsed`) "
                    + "SELECT `id`, `title`, `target`, `created`, `time_set`, `color`, `collapsed` "
                    + "FROM `countdowns`");
            db.execSQL("DROP TABLE `countdowns`");
            db.execSQL("ALTER TABLE `countdowns_new` RENAME TO `countdowns`");
            db.execSQL("CREATE INDEX IF NOT EXISTS `countdowns_target` ON `countdowns` (`target`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `pancake_counter` (`id` INTEGER NOT NULL, "
                    + "`count` INTEGER NOT NULL, `last_count_date` TEXT NOT NULL DEFAULT '', "
                    + "PRIMARY KEY(`id`))");
            LegacyPreferences.importCounter(app, db);
        }
        };
    }

    /** Counters that count up from a start; every existing one keeps counting down. */
    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `countdowns` ADD COLUMN `count_up` INTEGER NOT NULL DEFAULT 0");
        }
    };
}
