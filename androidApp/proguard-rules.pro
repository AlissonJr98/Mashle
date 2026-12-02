# Regras do R8 / ProGuard para builds de release do Mashle.
# Mantém apenas o estritamente necessário para serialização de rotas e rastreio seguro.

# Mantém números de linha nos rastreamentos de erro sem expor nomes de variáveis locais
-keepattributes SourceFile,LineNumberTable

# Mantém as classes @Serializable de rotas do Navigation Compose após ofuscação R8
-keepclassmembers class com.mashle.app.ui.navigation.** {
    *** Companion;
    *** serializer();
}
-keep class com.mashle.app.ui.navigation.**$$serializer { *; }
