package io.cote.xdg;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import java.io.File;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class XdgBaseDirsTest {

    /**
     * Tests that you can override the defaults by passing in custom locations for the config, data, state, and cachen
     * dirs. Even though you pass in a home directory, it ignores using that.
     */
    @Test
    void usesXdgEnvWhenPresent() {
        // @formatter:off
        XdgBaseDirs dirs = new XdgBaseDirs(
          "/home/walter",
          "/tmp/some-custom-place/xdg-config",
          "/tmp/some-custom-place/xdg-data",
          "/tmp/some-custom-place/xdg-state",
          "/tmp/some-custom-place/xdg-cache",
          new String[]{"/tmp/some-data-dir1","/tmp/some-data-dir2"},
          new String[]{"/tmp/some-config-dir2","/tmp/some-config-dir2"}
        );

        assertThat(dirs.configDir()).
                         isEqualTo(Path.of("/tmp/some-custom-place/xdg-config"));

        assertThat(dirs.dataDir()).
                         isEqualTo(Path.of("/tmp/some-custom-place/xdg-data"));

        assertThat(dirs.stateDir()).
                         isEqualTo(Path.of("/tmp/some-custom-place/xdg-state"));

        assertThat(dirs.cacheDir()).
                         isEqualTo(Path.of("/tmp/some-custom-place/xdg-cache"));

        assertThat(dirs.dataDirs()).containsExactly(Path.of("/tmp/some-data-dir1"), Path.of("/tmp/some-data-dir2"));
        // @formatter:on
    }

    @Test
    void fallsBackToUserHomeWhenXdgMissing() {
        // @formatter:off
        XdgBaseDirs dirs = new XdgBaseDirs(
          "/home/walter",
          null,
          null,
          null,
          null,
          null,
          null);

        assertThat(dirs.configDir()).isEqualTo(Path.of("/home/walter/.config"));

        assertThat(dirs.dataDir()).isEqualTo(Path.of("/home/walter/.local/share"));

        assertThat(dirs.stateDir()).isEqualTo(Path.of("/home/walter/.local/state"));

        assertThat(dirs.cacheDir()).isEqualTo(Path.of("/home/walter/.cache"));

        assertThat(dirs.dataDirs()).isEqualTo(new Path[]{Path.of("/usr/local/share/"),Path.of("/usr/share/")});
        assertThat(dirs.configDirs()).isEqualTo(new Path[]{Path.of("/etc/xdg")});
        // @formatter:on
    }

    @Test
    void testDirsCreation() {
        Path[] dataDirs = new Path[]{Path.of("/tmp/some-data-dir1"), Path.of("/tmp/some-data-dir2")};
        Path[] configDirs = new Path[]{Path.of("/tmp/some-config-dir2"), Path.of("/tmp/some-config-dir3")};
        XdgBaseDirs withDirs = new XdgBaseDirs("/home/donny", null, null, null, null,
                                               new String[]{"/tmp/some-data-dir1", "/tmp/some-data-dir2"},
                                               new String[]{"/tmp/some-config-dir2", "/tmp/some-config-dir3"});

        assertThat(withDirs.dataDirs()).containsExactly(dataDirs);
        assertThat(withDirs.configDirs()).containsExactly(configDirs);

        // test that they're cloned
        dataDirs[0] = Path.of("changedConfig");
        assertThat(withDirs.dataDirs()).doesNotContain(dataDirs[0]);

        configDirs[0] = Path.of("changedConfig");
        assertThat(withDirs.configDirs()).doesNotContain(configDirs[0]);


    }

    @Test
    @Execution(ExecutionMode.SAME_THREAD)
    void testPathsCreation(@TempDir File tempHomeDir,
                           @TempDir File tempEnvSetDir) {

        // Test that paths are constructed with file defaults in there's no env vars set
        XdgBaseDirs dirs = XdgBaseDirs.forDirectory(tempHomeDir.getAbsolutePath());
        assertThat(dirs.configDir()).isEqualTo(
          Path.of(tempHomeDir.getAbsolutePath(), ".config"));
        assertThat(dirs.dataDir()).isEqualTo(
          Path.of(tempHomeDir.getAbsolutePath(), ".local", "share"));
        assertThat(dirs.cacheDir()).isEqualTo(Path.of(tempHomeDir.getAbsolutePath(), ".cache"));
        assertThat(dirs.stateDir()).isEqualTo(
          Path.of(tempHomeDir.getAbsolutePath(), ".local", "state"));

        // Test that env vars will override the default paths

        // save original values to not mess up other things
        record Vars(String config, String data, String cache, String state) {
        }
        Vars originalSystemProperties = new Vars(System.getProperty("XDG_CONFIG_HOME"),
                                                        System.getProperty("XDG_DATA_HOME"),
                                                        System.getProperty("XDG_CACHE_HOME"),
                                                        System.getProperty("XDG_STATE_HOME"));

        // just store these here so I don't have a bunch of vars
        Vars testNames = new Vars("config-test-" + UUID.randomUUID(), "data-test-" + UUID.randomUUID(),
                                                  "cache-test-" + UUID.randomUUID(), "state-test-" + UUID.randomUUID());

        try {

            // set env and then check that it uses these to override the defaults.

            System.setProperty("XDG_CONFIG_HOME", tempEnvSetDir.getAbsolutePath() + "/" +testNames.config());
            System.setProperty("XDG_DATA_HOME", tempEnvSetDir.getAbsolutePath() + "/" +testNames.data());
            System.setProperty("XDG_CACHE_HOME", tempEnvSetDir.getAbsolutePath() + "/" +testNames.cache());
            System.setProperty("XDG_STATE_HOME", tempEnvSetDir.getAbsolutePath() + "/" +testNames.state());

            XdgBaseDirs envOverride = XdgBaseDirs.forDirectory(tempHomeDir.getAbsolutePath());

            assertThat(envOverride.configDir()).isEqualTo(Path.of(tempEnvSetDir.getAbsolutePath(), testNames.config()));
            assertThat(envOverride.dataDir()).isEqualTo(Path.of(tempEnvSetDir.getAbsolutePath(), testNames.data()));
            assertThat(envOverride.cacheDir()).isEqualTo(Path.of(tempEnvSetDir.getAbsolutePath(), testNames.cache()));
            assertThat(envOverride.stateDir()).isEqualTo(Path.of(tempEnvSetDir.getAbsolutePath(),testNames.state()));

        } finally {
            // set back to original values to not mess with other tests
            if (originalSystemProperties.config() == null) { System.clearProperty("XDG_CONFIG_HOME");}
            else { System.setProperty("XDG_CONFIG_HOME", originalSystemProperties.config());}

            if (originalSystemProperties.data() == null) { System.clearProperty("XDG_DATA_HOME");}
            else { System.setProperty("XDG_DATA_HOME", originalSystemProperties.data());}

            if (originalSystemProperties.cache() == null) { System.clearProperty("XDG_CACHE_HOME");}
            else { System.setProperty("XDG_CACHE_HOME", originalSystemProperties.cache());}

            if (originalSystemProperties.state() == null) { System.clearProperty("XDG_STATE_HOME");}
            else { System.setProperty("XDG_STATE_HOME", originalSystemProperties.state());}

        }


    }

    @Test
    void testGetSystemOverEnvValue() {
        String originalPathValue = System.getenv("PATH");

        assertThat(XdgBaseDirs.getSystemOverEnvValue("PATH")).isEqualTo(originalPathValue);

        // Now override it with a system property
        String sysPropertyOverrideValue = originalPathValue + UUID.randomUUID();
        System.setProperty("PATH", sysPropertyOverrideValue);

        assertThat(XdgBaseDirs.getSystemOverEnvValue("PATH")).isNotEqualTo(originalPathValue);
        assertThat(XdgBaseDirs.getSystemOverEnvValue("PATH")).isEqualTo(sysPropertyOverrideValue);

        // Now clear out the system property
        System.clearProperty("PATH");
        assertThat(XdgBaseDirs.getSystemOverEnvValue("PATH")).isEqualTo(originalPathValue);
    }

}