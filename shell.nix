{
  pkgs ? import <nixpkgs> { },
}:

let
  jdk = pkgs.jdk21;

  nativeLibs = with pkgs; [
    gtk3
    glib
    libXxf86vm
    libGL
    libXtst
  ];
in
pkgs.mkShell {
  packages = [
    jdk
    pkgs.maven
  ]
  ++ nativeLibs;

  JAVA_HOME = "${jdk}";

  LD_LIBRARY_PATH = pkgs.lib.makeLibraryPath nativeLibs;
}
