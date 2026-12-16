# Empresas e Serviços Terceiros (Suboperadores) — Mashle

**Última atualização:** 16 de dezembro de 2026  
**Contato de privacidade:** `suportemashle@gmail.com`

Em nome da transparência prevista na LGPD, listamos abaixo **todas** as empresas e SDKs de terceiros integrados ao **Mashle** e exatamente quais dados cada um pode receber.

> **Importante:** o Mashle **não** utiliza SDKs de anúncios (ex.: AdMob), **não** utiliza analytics/rastreamento comportamental (ex.: Firebase Analytics, Crashlytics, Meta/Facebook SDK), **não** usa cookies e **não** envia dados para APIs de Inteligência Artificial.

| Empresa / Serviço | Finalidade no Mashle | Quais dados recebe | Obrigatório ou Opcional |
| :--- | :--- | :--- | :--- |
| **Google LLC — Firebase Authentication** | Login por e-mail/senha ou Google e armazenamento seguro de hash de senhas | E-mail, identificador único (`UID`), token de sessão e (se usar login Google) nome e foto de perfil | Obrigatório para conta |
| **Google LLC — Cloud Firestore** *(região `southamerica-east1` — São Paulo)* | Sincronização privada de backup entre aparelhos e recursos sociais opcionais | Perfil físico, histórico de peso e medidas (coleção privada do titular) e, se ativado pelo usuário, perfil social (`@usuario`, bio, avatar, amizades e reações) | Obrigatório para nuvem (perfil social é opcional) |
| **Google LLC — Firebase App Check (Play Integrity)** | Proteção contra bots, fraudes e acessos fora do app oficial | Sinais técnicos de integridade do aplicativo e do dispositivo | Obrigatório (segurança) |
| **Google LLC — AndroidX Credential Manager / Google Identity** | Fluxo nativo "Continuar com Google" | Token de autenticação Google (ID Token) | Opcional (apenas se escolher login Google) |
| **Android Health Connect** *(execução local no aparelho)* | Importar pesagens de balanças inteligentes ou exportar pesagens manuais | Registros de peso (`READ_WEIGHT` / `WRITE_WEIGHT`) localmente no dispositivo | 100% opcional (exige permissão expressa) |
| **GitHub Inc. — GitHub Releases** *(apenas builds de teste/debug)* | Verificação de atualizações de teste via `version.json` e download do APK com validação SHA-256 | Nenhum dado pessoal do usuário (apenas requisição HTTPS pública de download) | Apenas builds de teste (inexistente na versão Play Store) |

---

## O que permanece 100% local no seu aparelho (não enviado a nenhuma empresa)
- **Fotos de progresso** (armazenadas apenas na pasta privada interna do app).
- **Banco SQLCipher criptografado** com chave guardada no **Android Keystore**.
- **Relatórios PDF/CSV**, **Backup Completo JSON**, **cartões compartilháveis PNG** e **lembretes locais** (gerados diretamente no seu celular).
- **Registros de hidratação, treinos, sono/energia, metas por medida e hábitos personalizados**.

Em caso de dúvidas sobre qualquer suboperador listado acima, escreva para `suportemashle@gmail.com`.
