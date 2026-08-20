# Arquitetura do Sistema — Tem na Área (Web + App Android)

Este documento detalha o funcionamento técnico, o fluxo de comunicação entre as camadas e as garantias de segurança e performance implementadas.

---

## 1. Diagrama de Fluxo e Comunicação

```text
[ Usuário / Operador ]
         |
         v
+-------------------------------------------------------------+
|                     Ambiente de Execução                    |
|                                                             |
|   [ Navegador Desktop / Mobile ]   ou   [ App Android ]     |
|              |                                 |            |
|              v                                 v            |
|       (window.print)                  (WebView Segura)      |
|              |                                 |            |
|              |                    window.TemNaAreaPrinter   |
|              |                                 |            |
|              |                                 v            |
|              |                     TemNaAreaPrinterBridge   |
|              |                                 |            |
|              |                                 v            |
|              |                          PrinterManager      |
|              |                                 |            |
|              |                    +------------+-----------+|
|              |                    |                        ||
|              |                    v                        v|
|              |               PrintQueue            EscPosBuilder
|              |                    |                        ||
|              |                    +------------+-----------+|
|              |                                 |            |
|              |                                 v            |
|              |                    BluetoothPrinterConnection|
|              |                                 |            |
+--------------+---------------------------------+------------+
               |                                 |
               |                                 v
               |                    [ Bluetooth RFCOMM / SPP ]
               v                                 |
     [ Diálogo Sistema ]                         |
               |                                 |
               +----------------+----------------+
                                |
                                v
                   [ Impressora Térmica 58mm / 80mm ]
```

---

## 2. Isolamento Multi-Tenant e Autenticação

1. **Autenticação Centralizada**: O aplicativo Android nunca gerencia nem armazena senhas localmente. A autenticação é feita diretamente no backend via WebView autenticada por cookies/tokens de sessão (HTTPS HttpOnly).
2. **Identificação de Perfis (Roles)**:
   * **Administrador**: Acesso total ao dashboard, relatórios e configuração de impressoras.
   * **Garçom**: Acesso ao mapa de mesas, comanda e disparo de pedidos para a cozinha.
   * **Atendente**: Operação de balcão, delivery e fechamento de pedidos.
   * **Entregador**: Visualização dos pedidos atribuídos e rotas de entrega.
3. **Validação no Backend**: O frontend e a bridge apenas transmitem o `tenantId` e `orderId` como metadados adicionais. A autorização de acesso e consulta permanece sob validação estrita no servidor.

---

## 3. Motor ESC/POS e Compatibilidade de Impressoras

O motor nativo foi construído em Kotlin sem bibliotecas externas pesadas, garantindo compatibilidade direta com impressoras térmicas padrão do mercado (ex: XP-58, POS-58, Goojprt, Sunmi, Epson, Daruma, etc.):

* **Tamanho de Bobina**:
  * 58mm: 32 colunas de caracteres.
  * 80mm: 48 colunas de caracteres.
* **Codificação de Caracteres**: Suporte a `CP860` (Português Brasil) com fallback para `CP850` e `ISO-8859-1` para acentuação correta (`ç`, `ã`, `é`, `ó`, etc.).
* **Comandos Especiais**:
  * Corte de papel (`GS V`).
  * Abertura de gaveta de dinheiro (`ESC p`).
  * Geração nativa de QR Code (`GS ( k`) para pagamentos PIX imediatos no balcão ou delivery.

---

## 4. Fila Persistente e Proteção contra Impressão Duplicada

* **Idempotência por `printJobId`**: Cada requisição de impressão enviada pela bridge é registrada na `PrintQueue`. Se um pedido já estiver no estado `PRINTED`, requisições repetidas com o mesmo ID são ignoradas, evitando que o restaurante gaste bobina com impressões duplicadas em momentos de oscilação de rede.
* **Sobrevivência a Falhas**: Se a impressora estiver desligada ou despareada no momento do envio, o trabalho permanece registrado como `PENDING` na fila local, podendo ser reenviado assim que a conexão for reestabelecida.

---

## 5. Resiliência Offline

Se o estabelecimento perder o acesso à internet momentaneamente:
1. O aplicativo exibe uma tela limpa de estado sem conexão com botão de **Tentar Novamente**.
2. A configuração de impressora padrão, largura do papel e a fila local de trabalhos permanecem intactas no armazenamento seguro (`SharedPreferences`).
3. Ao restabelecer a conexão, o operador pode recarregar a tela com um toque sem perder suas preferências.
