# Bloody-Sever

源码来源：bloody-sever-1.20.1

用 JDK 17，从当前版本目录运行 Gradle Wrapper。构建配置以 build.gradle 为准。

Forge：net.minecraftforge:forge:1.20.1-47.2.21

从授权渠道获取依赖，并将以下版本放到本目录的 libs 文件夹。
epicfight-forge-20.9.7-1.20.1.jar, bloodybits-1.3.4-1.20.1.jar；启用 womQA 时另需 wom-20.1.8.5.6.jar

构建脚本中的本地依赖声明

    implementation fg.deobf('local:epicfight-forge:20.9.7-1.20.1')
    implementation fg.deobf('local:bloodybits:1.3.4-1.20.1')
    if(project.hasProperty('womQA')) implementation fg.deobf('local:wom:20.1.8.5.6')
