# Bloody-Sever

源码来源：bloody-sever-1.19.2

用 JDK 17，从当前版本目录运行 Gradle Wrapper。构建配置以 build.gradle 为准。

Forge：net.minecraftforge:forge:1.19.2-43.4.1

从授权渠道获取依赖，并将以下版本放到本目录的 libs 文件夹。
epicfight-19.5.26.jar, bloodybits-1.2.1-1.19.2.jar

构建脚本中的本地依赖声明

    implementation fg.deobf('local:epicfight:19.5.26')
    implementation fg.deobf('local:bloodybits:1.2.1-1.19.2')
