# Tem na Área — Aplicativo Android Oficial & Motor de Impressão Nativo (ESC/POS)

Aplicativo Android nativo integrado ao SaaS **Tem na Área** com suporte completo a **impressão térmica direta Bluetooth Classic 58mm/80mm (ESC/POS)**, sem necessidade de aplicativos intermediários como RawBT ou serviços de impressão externos.

---

## 🎯 Arquitetura Unificada

```text
                         TEM NA ÁREA
                              |
                         MESMO SAAS
                              |
              +---------------+---------------+
              |                               |
           WEB/HTTPS                        APP
              |                               |
       Navegador comum                 Android nativo
              |                               |
       Sistema Web                  WebView + Bridge
              |                               |
       Impressão Web                 Impressão Nativa
              |                               |
              |                       ESC/POS direto
              |                               |
              |                    Bluetooth / USB / Wi-Fi
              |                               |
              +---------------+---------------+
                              |
                         IMPRESSORA
```

### Regras Fundamentais Atendidas:
1. **Não cria dois SaaS**: O app carrega o frontend oficial do SaaS (`https://pdv.temnaarea.site`) em uma WebView segura com TLS obrigatório e isolamento de tenant.
2. **Preserva a Impressão Web**: No navegador (Chrome/Edge/Firefox no PC, tablet ou celular), a impressão Web continua 100% funcional.
3. **Impressão Nativa no App**: Quando acessado pelo aplicativo Android, a JavaScript Bridge `window.TemNaAreaPrinter` é detectada automaticamente para envio direto de comandos binários ESC/POS via Bluetooth para a impressora de 58mm ou 80mm.
4. **Sem dependência de RawBT**: Comunicação RFCOMM direta via SPP Bluetooth nativo.

---

## 📂 Estrutura do Projeto

```text
app-play/
├── app/                                 # Módulo Android Kotlin
│   ├── src/main/
│   │   ├── AndroidManifest.xml          # Permissões Bluetooth Android 10 a 15
│   │   ├── java/com/temnaarea/app/
│   │   │   ├── App.kt                   # Application Singleton
│   │   │   ├── config/                  # URLs, Whitelist de Domínios e Segurança
│   │   │   ├── bridge/                  # JavascriptInterface Bridge (window.TemNaAreaPrinter)
│   │   │   ├── printer/
│   │   │   │   ├── PrinterManager.kt    # Fachada principal de conexão e fila
│   │   │   │   ├── PrinterConnection.kt # Interface de conexão
│   │   │   │   ├── bluetooth/           # Bluetooth Classic SPP & Scanner
│   │   │   │   ├── usb/                 # USB Host POS
│   │   │   │   ├── wifi/                # Socket TCP/IP porta 9100
│   │   │   │   ├── escpos/              # EscPosBuilder & Templates de Recibo
│   │   │   │   ├── queue/               # Fila persistente com prevenção de duplicidade
│   │   │   │   └── model/               # Modelos de dados
│   │   │   ├── ui/                      # MainActivity & PrinterSettingsActivity
│   │   │   └── util/                    # NetworkUtils & PermissionHelper
│   │   └── res/                         # Layouts, Drawables vetoriais e Recursos
│   ├── build.gradle.kts                 # Configuração Gradle do App (compileSdk 35)
│   └── proguard-rules.pro               # Regras R8/ProGuard para Play Store
├── web-sdk/                             # SDK para o Frontend do SaaS
│   ├── temnaarea-printer-sdk.js         # Cliente JS com detecção automática (Nativo / Web)
│   ├── temnaarea-printer-sdk.d.ts       # Definições TypeScript
│   └── demo.html                        # Página de demonstração interativa
├── PLAY_STORE_GUIDE.md                  # Passo a passo de publicação na Google Play
├── ARCHITECTURE.md                      # Documentação de Arquitetura Detalhada
├── build.gradle.kts                     # Gradle Root
├── settings.gradle.kts                  # Configurações de Projeto
└── keystore.properties.example          # Exemplo de configuração de assinatura de Release
```

---

## 🚀 Como Abrir e Compilar no Android Studio

1. Abra o **Android Studio** (versão Ladybug ou superior recomendada).
2. Selecione **Open** e escolha a pasta `c:\Users\Luiz\Desktop\app-play`.
3. Aguarde o Gradle sincronizar as dependências automaticamente.
4. Conecte um celular Android via cabo USB (ou inicie um emulador).
5. Clique em **Run ▶️** para instalar e testar o app em modo Debug.

---

## 📱 JavaScript Bridge (`window.TemNaAreaPrinter`)

O aplicativo expõe os seguintes métodos nativos para o frontend web:

| Método | Descrição |
|---|---|
| `isAvailable()` | Retorna `{ success: true, available: true, version: "1.0.0" }` |
| `getStatus()` | Retorna status da impressora (conectada, endereço, fila de trabalhos) |
| `listPrinters()` | Lista impressoras Bluetooth pareadas no Android |
| `setDefaultPrinter(json)` | Define uma impressora como padrão para os próximos disparos |
| `printOrder(jsonPayload)` | Imprime recibo de cliente / pedido completo com itens e valores |
| `printKitchenOrder(jsonPayload)` | Imprime comanda setorizada (COZINHA, BAR, FORNO) |
| `printCashClosing(jsonPayload)` | Imprime relatório de fechamento de caixa |
| `testPrint(jsonPayload)` | Imprime cupom diagnóstico de teste |
| `openNativeSettings()` | Abre a tela nativa de busca e conexão Bluetooth |

---

## 💻 Integração no SaaS Frontend

Para utilizar no frontend do **Tem na Área**, importe o `web-sdk/temnaarea-printer-sdk.js`:

```javascript
import TemNaAreaPrinterClient from './temnaarea-printer-sdk.js';

// Disparo de pedido (usa automaticamente o app se disponível, senão abre a impressão web)
const result = await TemNaAreaPrinterClient.printOrder({
    orderNumber: "1842",
    establishmentName: "RESTAURANTE TEM NA ÁREA",
    items: [
        { name: "X-Burguer Especial", quantity: 2, unitPrice: "18.00", totalPrice: "36.00" },
        { name: "Refrigerante Lata", quantity: 1, unitPrice: "6.00", totalPrice: "6.00" }
    ],
    subtotal: "42.00",
    total: "42.00",
    paymentMethod: "PIX",
    qrCodeData: "00020126360014BR.GOV.BCB.PIX..."
});
```

---

## 🛡️ Segurança & Play Store

* **HTTPS Estrito**: Configuração de segurança de rede (`network_security_config.xml`) bloqueia tráfego cleartext não seguro.
* **Permissões Bluetooth Modernas**: Utiliza `BLUETOOTH_SCAN` com a flag `neverForLocation` (Android 12+) e `BLUETOOTH_CONNECT`, sem exigir permissão de GPS em segundo plano.
* **Idempotência**: Cada impressão gera um `printJobId` único. Se houver falha de rede ou clique duplo, o sistema não duplica a impressão física.
