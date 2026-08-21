
# Documentação Técnica - App Tem na Área

Este documento fornece uma visão geral técnica do aplicativo, sua arquitetura, fluxos principais e especificações de integração.

## 1. Visão Geral
O **Tem na Área** é um aplicativo Android nativo projetado para servir como uma ponte de hardware (PDV/Impressão) para uma plataforma SaaS de gestão de restaurantes. Ele combina um motor de renderização Web (WebView) com funcionalidades nativas robustas de impressão ESC/POS e conectividade Bluetooth.

## 2. Arquitetura do Projeto
- **Linguagem:** Kotlin
- **UI:** XML / Material Design 3 (Redesign Moderno 60/30/10)
- **Integração Web:** JavaScript Bridge (Ponte Nativa)
- **Motor de Impressão:** Driver nativo ESC/POS para Bluetooth e Wi-Fi.

## 3. Identidade Visual (Regra 60/30/10)
- **Fundo (60%):** Roxo Profundo (`#17102F`)
- **Leitura (30%):** Lilás Claro / Branco (`#F7F5FA`)
- **Destaques (10%):** 
    - Magenta (`#E50068`) - Botões principais de ação.
    - Amarelo (`#FFD21C`) - Ícones, foco e elementos de atenção.

## 4. Integração com o Back-end (JS Bridge)
O aplicativo expõe o objeto `window.TemNaAreaPrinter` para o ambiente web.

### Principais Métodos:
- `printOrder(json)`: Imprime o recibo do cliente.
- `printKitchenOrder(json)`: Imprime a comanda de produção (Cozinha/Bar).
- `printCashClosing(json)`: Imprime o relatório de fechamento de caixa.
- `getStatus()`: Retorna o estado da impressora.

### Resiliência de Dados (Mapeamento de Itens)
Para evitar falhas de integração, o sistema de impressão aceita múltiplas nomenclaturas para o mesmo campo:
- **Preço Unitário:** `unitPrice`, `price`, `preco`, `unit_price`, `valor`.
- **Preço Total:** `totalPrice`, `total`, `total_item`, `preco_total`.

## 5. Sistema de Impressão e Auditoria
O aplicativo processa os dados antes de enviá-los para a bobina:
1. **Fallback de Preço:** Se o total do item vier zerado (`0.00`), o App recalcula automaticamente usando `quantidade x preço unitário`.
2. **Cálculo de Troco:** Calculado dinamicamente no App através da diferença entre `changeFor` e `total`.
3. **Log de Auditoria:** Todas as operações podem ser monitoradas via Logcat usando a tag `TEM_NA_AREA_AUDIT`.

## 6. Configurações de Hardware
- **Impressoras Suportadas:** Térmicas Bluetooth (ESC/POS) e Wi-Fi (IP/Porta).
- **Largura da Bobina:** Suporte a 58mm (padrão) e 80mm (configurável).
- **Créditos no Cupom:** Inclui a linha de desenvolvimento "Desenvolvido por KorenTech".

---
**Última atualização:** 21 de Agosto de 2026
**Desenvolvedor:** NetoLuiz / KorenTech
