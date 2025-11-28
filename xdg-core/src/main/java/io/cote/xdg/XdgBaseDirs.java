package io.cote.xdg;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Stores and retrieves application config and data based on
 * <a href="https://specifications.freedesktop.org/basedir/0.8/">the XDG method</a>, Version 0.8.
 * <p/>
 * NOTE: <code>$XDG_RUNTIME_DIR</code> is not implemented because I don't know how to.
 *
 * @author ChatGPT 5.1, Coté
 * @version 0.1
 * @see <a href="https://specifications.freedesktop.org/basedir/0.8/">XDG Base Directory Specification</a>, Version 0.8.
 * @since 20251127
 */
public final class XdgBaseDirs {

    private final String userHome;
    private final String xdgConfigHome;
    private final String xdgDataHome;
    private final String xdgStateHome;
    private final String xdgCacheHome;

    // the spec allows for listing out more than one data and config dir.
    // the spec says that $XDG_DATA_HOME and $XDG_CONFIG_HOME are always
    // look at first and are "the most important," suggesting that
    // when you look up values, you go with the first one you find in order
    // of listing - just like with the classpath.
    // added Lists to make it very clear that these are different from the others.
    private final String[] xdgDataDirsList;
    private final String[] xdgConfigDirsList;

    private static final String[] EMPTY_STRING_ARRAY = new String[0];

    /**
     * Creates a new config based on the current user based on the Java property <code>user.home</code>, or the current
     * directory (.) if <code>user.home</code> is not set. It then sets the XDG locations following this precedence: use
     * a system property (passed in with -D), use an environment variable, use the default values from the spec.
     * <p>
     * This factory also uses the values of <code>XDG_CONFIG_HOME</code>, <code>XDG_DATA_HOME</code>,
     * <code>XDG_STATE_HOME</code>,
     * <code>XDG_CACHE_HOME</code>, <code>XDG_DATA_DIRS</code>, and <code>XDG_CONFIG_DIRS</code>
     * <a href="https://specifications.freedesktop.org/basedir/latest/"></a>per the XDG spec</a>.
     */
    public static XdgBaseDirs forCurrentUser() {
        String userHome = System.getProperty("user.home", ".");
        return forDirectory(userHome);


    }

    /**
     * Creates a new config using the passed in <code>baseDirectory</code> instead of the current user directory.
     *
     * @param baseDirectory the direcory to use for XDG directories. See {@link #forCurrentUser()} for how values are
     *                      determined.
     * @return the new <code>XdgBaseDires</code>
     */
    public static XdgBaseDirs forDirectory(String baseDirectory) {
        return new XdgBaseDirs(baseDirectory, null, null, null, null);
    }

    /**
     * Create an instance using the passed in params. Only <code>appName</code> is required. Other vars should be left
     * <code>null</code> or empty if you are <b>not</b> overriding the default values and dir locations per
     * <a href="https://specifications.freedesktop.org/basedir/0.8/">the spec</a>.
     *
     * @param userHome          If userHome is empty, the current directory (.) will be used.
     * @param xdgConfigHome     override for $XDG_CONFIG_HOME.
     * @param xdgDataHome       override for $XDG_DATA_HOME.
     * @param xdgStateHome      override for $XDG_STATE_HOME.
     * @param xdgCacheHome      override for $XDG_CACHE_HOME.
     * @param xdgConfigDirsList list of directories to scan for config. The order specified precidence. These
     *                          directories should be absolute or they will be used at relative to the currenty
     *                          directory. If xdgConfigHome is set, it will have precidence in lookups.
     * @param xdgDataDirsList   same as <code>xdgConfigDirs</code>, except for data.
     */
    public XdgBaseDirs(String userHome,
                       String xdgConfigHome,
                       String xdgDataHome,
                       String xdgStateHome,
                       String xdgCacheHome,
                       String[] xdgDataDirsList,
                       String[] xdgConfigDirsList) {
        this.userHome = userHome != null && !userHome.isBlank() ? userHome : ".";
        this.xdgConfigHome = emptyToNull(xdgConfigHome);
        this.xdgDataHome = emptyToNull(xdgDataHome);
        this.xdgStateHome = emptyToNull(xdgStateHome);
        this.xdgCacheHome = emptyToNull(xdgCacheHome);

        if (xdgDataDirsList != null) {
            this.xdgDataDirsList = xdgDataDirsList.clone();
        } else {
            // "If $XDG_DATA_DIRS is either not set or empty, a value equal to /usr/local/share/:/usr/share/ should be used."
            this.xdgDataDirsList = new String[]{"/usr/local/share/","/usr/share/"};
        }

        if (xdgConfigDirsList != null) {
            this.xdgConfigDirsList = xdgConfigDirsList.clone();
        } else {
            // "If $XDG_CONFIG_DIRS is either not set or empty, a value equal to /etc/xdg should be used."
            this.xdgConfigDirsList = new String[]{"/etc/xdg"};
        }

    }

    /**
     * Convenience method to leave off <code>$XDG_DATA_DIRS</code> and <code>$XDG_CONFIG_DIRS</code>.
     */
    public XdgBaseDirs(String userHome,
                       String xdgConfigHome,
                       String xdgDataHome,
                       String xdgStateHome,
                       String xdgCacheHome) {

        this(userHome, xdgConfigHome, xdgDataHome, xdgStateHome, xdgCacheHome, EMPTY_STRING_ARRAY, EMPTY_STRING_ARRAY);

    }

    public Path configDir() {
        return resolvePath("XDG_CONFIG_HOME",xdgConfigHome, ".config");
    }

    private Path resolvePath(String xdgName,
                             String xdgValue,
                             String defaultPath) {
        var base = xdgValue;
        if (base == null) {
            // look at -D if it is not already set
            base = getSystemOverEnvValue(xdgName);
            if (base == null) {
                base = makeDefaultPath(defaultPath);
            }
        }

        return Paths.get(base);
    }

    public Path dataDir() {
        return resolvePath("XDG_DATA_HOME",xdgDataHome, ".local/share");
    }

    public Path stateDir() {
        return resolvePath("XDG_STATE_HOME", xdgStateHome, ".local/state");
    }

    public Path cacheDir() {
        return resolvePath("XDG_CACHE_HOME", xdgCacheHome, ".cache");
    }

    public Path[] dataDirs() {
        return Arrays.stream(emptyOrClone(xdgDataDirsList))
                     .filter(s -> s != null && !s.isEmpty())
                     .map(Paths::get)
                     .toArray(Path[]::new);
    }

    public Path[] configDirs() {

        return Arrays.stream(emptyOrClone(xdgConfigDirsList))
                     .filter(s -> s != null && !s.isEmpty())
                     .map(Paths::get)
                     .toArray(Path[]::new);
    }

    /**
     * Treat environment variables and -D variables the way String does: -D settings passed into the classpath override
     * environment variables.
     *
     * @param envVarName
     * @return value of the -D property if defined or the env var if defined next, or null, if nothing is defined or the
     * passed in <code>envVarName</code> was null.
     */
    static String getSystemOverEnvValue(String envVarName) {
        if (envVarName == null || envVarName.isBlank()) {
            return null;
        } else if (System.getProperty(envVarName) != null) {
            return System.getProperty(envVarName);
        } else if (System.getenv(envVarName) != null) {
            return System.getenv(envVarName);
        } else {
            return null;
        }
    }

    private String makeDefaultPath(String dir) {
        return userHome + "/" + dir;
    }

    private static String emptyToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }

    private static String[] emptyOrClone(String[] original) {
        if (original == null || original.length == 0) {
            return EMPTY_STRING_ARRAY;
        } else {
            return original.clone();
        }
    }

    private static final String XDG_LIST_SEPARATOR = ":";

    private static String[] splitXdgDirsList(String value) {

        if (value == null || value.isBlank()) {
            return EMPTY_STRING_ARRAY;
        }

        // XDG 0.8 spec does not specify being cross-platform, just that a
        // colon (:) separates the directories. So we just keep it to that.
        String[] parts = value.split(":");

        // We allow whitespace in path names, but we remove empty strings
        // since that is nonsense in all(?) file systems. This loses the knowledge
        // that the user was trying to specify and empty space dir, but life
        // will go on, as will the app using this code.
        List<String> cleaned = new ArrayList<>(parts.length);
        for (String p : parts) {
            if (!p.isEmpty()) {
                cleaned.add(p);
            }
        }

        if (cleaned.isEmpty()) {
            return EMPTY_STRING_ARRAY;
        } else {
            return cleaned.toArray(String[]::new);
        }

    }
}