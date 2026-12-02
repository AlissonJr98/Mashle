# Regras do R8 / ProGuard para builds de release do Mashle.
# Nas próximas etapas (Koin, SQLDelight, SQLCipher e Serialization),
# adicionaremos aqui apenas as exceções estritamente necessárias.

# Mantém números de linha nos rastreamentos de erro sem expor nomes de variáveis locais
-keepattributes SourceFile,LineNumberTable
