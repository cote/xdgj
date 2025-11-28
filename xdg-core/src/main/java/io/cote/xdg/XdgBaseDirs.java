package io.cote.xdg;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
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
     * @param xdgConfigDirsList list of directories to scan for config. The order specified precedence. These
     *                          directories should be absolute, or they will be used at relative to the current
     *                          directory. If xdgConfigHome is set, it will have precedence in lookups.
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
            this.xdgDataDirsList = EMPTY_STRING_ARRAY;
        }

        if (xdgConfigDirsList != null) {
            this.xdgConfigDirsList = xdgConfigDirsList.clone();
        } else {
            // "If $XDG_CONFIG_DIRS is either not set or empty, a value equal to /etc/xdg should be used."
            this.xdgConfigDirsList = EMPTY_STRING_ARRAY;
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


    // Returns either: explicitOverride, or -D, or env, or defaultValue
    private String resolveXdgValue(String xdgName,
                                   String explicitOverride,
                                   String defaultValue) {
        // 1. explicit override from constructor wins if non-blank
        if (explicitOverride != null && !explicitOverride.isBlank()) {
            return explicitOverride;
        }

        // 2. system property -DNAME=value
        var sys = System.getProperty(xdgName);
        if (sys != null && !sys.isBlank()) {
            return sys;
        }

        // 3. environment variable
        var env = System.getenv(xdgName);
        if (env != null && !env.isBlank()) {
            return env;
        }

        // 4. spec default
        return Path.of(userHome, defaultValue).toString();
    }

    //
    // User dirs, singles
    //

    public Path configDir() {
        return Path.of(resolveXdgValue("XDG_CONFIG_HOME", xdgConfigHome, ".config"));
    }

    public Path dataDir() {
        return Path.of(resolveXdgValue("XDG_DATA_HOME", xdgDataHome, ".local/share"));
    }

    public Path stateDir() {
        return Path.of(resolveXdgValue("XDG_STATE_HOME", xdgStateHome, ".local/state"));
    }

    public Path cacheDir() {
        return Path.of(resolveXdgValue("XDG_CACHE_HOME", xdgCacheHome, ".cache"));
    }

    //
    // System data dirs, multi-dirs
    //

    public Path[] dataDirs() {

        return cleanAndAddDefaults(xdgDataDirsList, new String[]{"/usr/local/share/", "/usr/share/"});
    }

    public Path[] configDirs() {

        return cleanAndAddDefaults(xdgConfigDirsList, new String[]{"/etc/xdg"});
    }

    /**
     * Takes in the directory name list and removes empty values. If there are no values set, returns the defaults
     * passed in.
     *
     * @param directoryNames directory names to look over.
     * @param defaultPaths   defaults to use if <code>directotyName</code> is null, empty, or contains only empty
     *                       entries.
     * @return the appropriate list of {@link Path}s
     */
    private static Path[] cleanAndAddDefaults(String[] directoryNames,
                                              String[] defaultPaths) {
        // We don't want to deal with null's, so normalize the input array (treat null as empty)
        String[] source = ((directoryNames == null) ? EMPTY_STRING_ARRAY : directoryNames);

        // First, collect all non-empty entries as Paths.
        // Spec 0.8 says to ignore empty values.
        List<Path> noEmpties = new ArrayList<>(source.length);
        for (String s : source) {
            // remove only *empty* entries, preserve whitespace in real names
            if (s != null && !s.isEmpty()) {
                noEmpties.add(Paths.get(s));
            }
        }

        // If nothing survived, fall back to defaults
        if (noEmpties.isEmpty()) {
            if (defaultPaths == null || defaultPaths.length == 0) {
                return new Path[0];
            }
            Path[] defaults = new Path[defaultPaths.length];
            for (int i = 0; i < defaultPaths.length; i++) {
                defaults[i] = Paths.get(defaultPaths[i]);
            }
            return defaults;
        }

        // Otherwise return the cleaned list as a Path[]
        return noEmpties.toArray(Path[]::new);
    }

    /**
     * If the passed in {@link String} is empty (<code>""</code> or only whitespace), returns null. Otherwise, it
     * returns the passed in {@link String}.
     *
     * @param toCheck {@link String} to check.
     * @return the original value or null as per above.
     */
    private static String emptyToNull(String toCheck) {
        return (toCheck == null || toCheck.isBlank()) ? null : toCheck;
    }


}