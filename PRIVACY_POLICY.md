# Política de Privacidade — Mashle

**Versão:** 1.0  
**Última atualização:** 16 de dezembro de 2026  
**Contato de Privacidade (Encarregado de Dados / LGPD):** `suportemashle@gmail.com`

A sua privacidade é prioridade no **Mashle**. Esta Política explica em linguagem simples quais dados o aplicativo utiliza, por que eles existem, quais empresas participam da infraestrutura técnica, como protegemos suas informações e como você pode baixar ou apagar tudo a qualquer momento, em conformidade com a **Lei Geral de Proteção de Dados Pessoais (LGPD — Lei nº 13.709/2018)**.

---

## 1. Público-alvo (Maiores de 18 anos)
Por tratar dados pessoais sensíveis ligados à saúde e composição corporal (Art. 5º, II da LGPD), o **Mashle é destinado exclusivamente a pessoas com 18 anos completos ou mais**. O aplicativo verifica a data de nascimento no cadastro inicial e bloqueia o uso por menores de 18 anos. Não coletamos intencionalmente dados de crianças ou adolescentes.

---

## 2. Quais dados coletamos e para quê (Minimização de Dados)
Coletamos apenas os dados estritamente necessários para os recursos que você usa:

- **Dados de conta (Firebase Authentication):** e-mail, identificador único (`UID`) e — caso você escolha "Continuar com Google" — nome e foto do perfil Google. Usados para autenticar seu acesso e sincronizar seus registros com segurança.
- **Perfil físico privado (inserido por você):** nome, data de nascimento (usada para confirmar maioridade 18+ e calcular estimativa de TMB/TDEE), sexo (incluindo opção "Outro/Prefiro não informar", usada no cálculo US Navy e TMB), altura e meta de peso.
- **Registros corporais privados:** histórico de peso (com nota/tags opcionais) e até **10 medidas corporais opcionais** (cintura, abdômen, quadril, peito, ombros, braço, antebraço, coxa, panturrilha e pescoço). Cada medida é opcional.
- **Registros de rotina salvos localmente no aparelho:** hidratação diária e meta de água, check-ins de treino (modalidade, duração e meta semanal), registros de sono e energia, metas por medida corporal, hábitos personalizados e carimbo de aceite dos Termos de Uso (data, hora e versão).
- **Fotos de progresso 100% locais e privadas:** fotos adicionadas pela galeria ou pela câmera com Guia de Pose ficam **exclusivamente na pasta privada interna do aplicativo no seu celular**, não aparecem na Galeria pública e **nunca são enviadas para a nuvem**.
- **Integração opcional com Android Health Connect:** somente se você conceder permissão expressa, o Mashle pode ler pesagens (`READ_WEIGHT`) de balanças/apps conectados ou gravar suas pesagens manuais (`WRITE_WEIGHT`). Nenhum outro tipo de dado de saúde é acessado.
- **Perfil social opcional (`@usuario`):** somente se você configurar seu `@usuario`, são gravados nome de exibição, biografia curta, cor/foto do avatar, lista de amizades e reações (`👏`, `🔥`, `💪`). Por privacidade padrão, **peso atual exato** e **variação de peso** vêm **desligados** e, quando desligados, nem sequer são enviados ao perfil público.

---

## 3. O que NÃO fazemos
- **Zero anúncios e zero rastreadores:** não usamos cookies, SDKs de publicidade, Firebase Analytics, Crashlytics ou ferramentas de rastreamento comportamental.
- **Zero venda ou compartilhamento comercial:** seus dados nunca são vendidos nem cedidos a terceiros para marketing.
- **Zero uso para treinar Inteligência Artificial:** seus registros de saúde e fotos **nunca** são enviados a APIs de IA nem utilizados para treinar modelos de aprendizado de máquina. Os insights do app são cálculos matemáticos executados localmente no seu aparelho.
- **Zero marketing sem consentimento separado:** não enviamos e-mails promocionais nem newsletter. Caso esse recurso passe a existir no futuro, ele exigirá uma autorização separada e desmarcada por padrão.

---

## 4. Empresas e serviços de terceiros (Suboperadores)
A lista completa de provedores técnicos que participam da operação do aplicativo e exatamente qual dado cada um recebe está disponível em [**SUBPROCESSORS.md**](SUBPROCESSORS.md) e dentro do aplicativo em **Configurações → Sobre o Mashle → Terceiros/SDKs**.

---

## 5. Como seus dados são protegidos
- **Criptografia local:** banco de dados criptografado com **SQLCipher** usando chave protegida no **Android Keystore**, com backup automático do Android desativado (`allowBackup="false"`).
- **Tráfego exclusivamente HTTPS:** conexões em texto claro (HTTP) são bloqueadas a nível de sistema operacional (`usesCleartextTraffic="false"`).
- **Bloqueio nativo:** opção de bloqueio por biometria/PIN (`BiometricPrompt`) e proteção contra captura na tela de recentes (`FLAG_SECURE`).
- **Nuvem isolada por titular:** Cloud Firestore (região `southamerica-east1` — São Paulo) com regras restritas ao próprio `UID`, validação de tipos/tamanhos e proteção contra bots/fraudes via **Firebase App Check (Play Integrity)**.
- **Senhas seguras:** senhas nunca ficam salvas em texto claro no app; o hash e a autenticação são gerenciados diretamente pelo Firebase Authentication.

---

## 6. Retenção, Portabilidade e Exclusão (Seus Direitos na LGPD)
Você tem controle total sobre seus dados diretamente no aplicativo, em **Configurações**:
1. **Baixar seus dados (Portabilidade):** exporte a qualquer momento em **PDF**, **CSV** ou **Backup Completo (.json)**.
2. **Corrigir seus dados:** edite seu perfil físico, pesos, medidas e perfil social diretamente no app.
3. **Apagar todo o histórico:** em *Configurações → Seus dados e conta → Apagar todos os meus dados*.
4. **Excluir permanentemente a conta:** em *Configurações → Seus dados e conta → Excluir minha conta permanentemente*, removendo imediatamente sua conta no Firebase Authentication, seus documentos privados e sociais no Cloud Firestore, seu `@usuario`, suas amizades, suas fotos locais e o banco SQLCipher.

---

## 7. Plano de Resposta a Incidentes de Segurança (ANPD)
Em caso de incidente de segurança que possa acarretar risco ou dano relevante aos titulares de dados, seguiremos nosso plano interno de contenção e comunicaremos a **Autoridade Nacional de Proteção de Dados (ANPD)** e os **usuários afetados** no prazo legal (em regra, até 3 dias úteis, conforme o Art. 48 da LGPD e a Resolução CD/ANPD nº 15/2024), informando a natureza dos dados afetados, os riscos envolvidos e as medidas adotadas.

---

## 8. Aviso sobre estimativas de saúde
Todos os indicadores exibidos pelo Mashle (IMC, % de gordura US Navy, Relação Cintura-Altura, Proporção V, TMB/TDEE, proteína e simulador calórico) são **estimativas educativas** para acompanhamento pessoal e **não substituem avaliação, diagnóstico ou prescrição médica ou nutricional**.

---

## 9. Contato de Privacidade e Encarregado de Dados (DPO)
Para dúvidas, solicitações de direitos da LGPD, denúncias de privacidade ou contato com o Encarregado pelo Tratamento de Dados Pessoais, envie um e-mail para:

**E-mail:** `suportemashle@gmail.com`
