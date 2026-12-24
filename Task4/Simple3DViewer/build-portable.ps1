$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    mvn.cmd -B clean package
    if ($LASTEXITCODE) { throw 'Maven build failed' }

    New-Item -ItemType Directory -Path target/input,target/portable | Out-Null
    Copy-Item target/cgvsu.jar target/input
    jpackage --type app-image --name Simple3DViewer --dest target/portable `
        --input target/input --main-jar cgvsu.jar --main-class com.cgvsu.Main `
        --add-modules java.se,jdk.unsupported,jdk.unsupported.desktop,jdk.charsets `
        --java-options '--enable-native-access=ALL-UNNAMED'
    if ($LASTEXITCODE) { throw 'jpackage failed' }

    Compress-Archive -Path target/portable/Simple3DViewer -DestinationPath target/Simple3DViewer-Windows.zip
}
finally {
    Pop-Location
}
