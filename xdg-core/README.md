# xdg-core

_Below mostly written by ChatGPT 5.1_

`xdg-core` is a small Java 17 library for working with the [XDG Base Directory Specification](https://specifications.freedesktop.org/basedir-spec/latest/) from Java. It gives you a single `XdgBaseDirs` object that knows how to find config, data, state, and cache directories for an application, following the spec and its defaults.

It is intentionally small and framework-free: no Spring, no logging, just path resolution.

## What it does

- Resolves the four main XDG “home” dirs:

    - `configDir()` → `$XDG_CONFIG_HOME` or `${user.home}/.config`
    - `dataDir()`   → `$XDG_DATA_HOME` or `${user.home}/.local/share`
    - `stateDir()`  → `$XDG_STATE_HOME` or `${user.home}/.local/state`
    - `cacheDir()`  → `$XDG_CACHE_HOME` or `${user.home}/.cache`

- Handles the list-style XDG dirs:

    - `dataDirs()`   → `$XDG_DATA_DIRS` split on `:`, or the spec default `/usr/local/share/` and `/usr/share/`
    - `configDirs()` → `$XDG_CONFIG_DIRS` split on `:`, or the spec default `/etc/xdg`

- Keeps its internal arrays immutable from the outside (defensive copies in and out).
- Uses `java.nio.file.Path` everywhere.

`$XDG_RUNTIME_DIR` is intentionally not implemented. I am not sure how to implement it.

## Basic usage

To use the defaults, construct an `XdgBaseDirs` and ask it for paths:

```java
import io.cote.xdg.XdgBaseDirs;

public class Example {
    public static void main(String[] args) {
        // Uses System.getProperty("user.home") as the base directory
        // app name is required in all uses
        XdgBaseDirs xdg = XdgBaseDirs.forCurrentUser("myapp");

        // Single “home” directories
        var configHome = xdg.configDir(); // e.g. /home/user/.config/myapp
        var dataHome   = xdg.dataDir();   // e.g. /home/user/.local/share/myapp
        var stateHome  = xdg.stateDir();  // e.g. /home/user/.local/state/myapp
        var cacheHome  = xdg.cacheDir();  // e.g. /home/user/.cache/myapp

        // Search paths from XDG_DATA_DIRS and XDG_CONFIG_DIRS
        var dataDirs   = xdg.dataDirs();   // Path[] of {/usr/local/share/,/usr/share/}
        var configDirs = xdg.configDirs(); // Path[] of {/etc/xdg}
    }
}
```

If you want to force a specific “home” directory (useful in tests):

```java
XdgBaseDirs xdg = XdgBaseDirs.forDirectory("/tmp/fake-home", "myapp");
```

This treats `/tmp/fake-home` as the user home, so your app’s config lives under `/tmp/fake-home/.config/myapp`, etc.

You can also bypass environment lookup entirely and wire everything explicitly:

```java
XdgBaseDirs xdg = new XdgBaseDirs(
    "/home/walter",                               // userHome
    "/tmp/some-custom-place/xdg-config",          // xdgConfigHome or null
    "/tmp/some-custom-place/xdg-data",            // xdgDataHome or null
    "/tmp/some-custom-place/xdg-state",           // xdgStateHome or null
    "/tmp/some-custom-place/xdg-cache",           // xdgCacheHome or null
    new String[]{"/tmp/some-data-dir1","/tmp/some-data-dir2"},     // XDG_DATA_DIRS
    new String[]{"/tmp/some-config-dir1","/tmp/some-config-dir2"}  // XDG_CONFIG_DIRS
);
```

## System properties vs environment variables

For the “home” directories, the library follows this precedence:

1. Java system property (e.g. `-DXDG_CONFIG_HOME=/tmp/config`)
2. Environment variable (`XDG_CONFIG_HOME`, `XDG_DATA_HOME`, etc.)
3. Default under `user.home` per the spec

For the list-style dirs (`XDG_DATA_DIRS`, `XDG_CONFIG_DIRS`), it:

- Attempts to read the values from the environment variables.
- If there are values, splits on `:` (per the XDG spec, not `File.pathSeparator`).
- Drops empty segments (from `::`), no error message is given.
- Preserves any whitespace inside or around path names.
- Falls back to the spec defaults if the env var is missing or empty.

The spec defaults are: 

- `If $XDG_DATA_DIRS is either not set or empty, a value equal to /usr/local/share/:/usr/share/ should be used.`
- `If $XDG_CONFIG_DIRS is either not set or empty, a value equal to /etc/xdg should be used.`

## Java version

`xdg-core` targets Java 17 and uses `java.nio.file.Path` for all path APIs.

## License

MIT License.
