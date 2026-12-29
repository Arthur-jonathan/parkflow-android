<div align="center">
  <h1>ParkFlow Android — Controle Mobile &amp; Impressão Térmica</h1>
  <p><strong>Aplicativo Android nativo em Java integrado à API Spring Boot via Retrofit2, com emissão física de tickets via impressora térmica Bluetooth.</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Android_Studio-3DDC84?style=flat-square&logo=android&logoColor=0f172a" alt="Android" />
    <img src="https://img.shields.io/badge/Java-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java" />
    <img src="https://img.shields.io/badge/Retrofit2_%2B_Gson-48B983?style=flat-square" alt="Retrofit2" />
    <img src="https://img.shields.io/badge/Bluetooth_ESC%2FPOS-0082FC?style=flat-square&logo=bluetooth&logoColor=white" alt="Bluetooth" />
  </p>

  <p>
    <a href="https://github.com/Arthur-jonathan/parkflow-android/releases/download/v1.0.0/ParkFlow-v1.0.apk">
      <img src="https://img.shields.io/badge/%E2%AC%87_Baixar_APK_Android_(v1.0)-38bdf8?style=for-the-badge&logo=android&logoColor=09131f" alt="Baixar APK ParkFlow" />
    </a>
    <a href="https://arthur-jonathan.github.io/demos/parkflow.html">
      <img src="https://img.shields.io/badge/Testar_App_no_Navegador-131a29?style=for-the-badge&logo=googlechrome&logoColor=c1f17b" alt="Demo ParkFlow" />
    </a>
    <a href="https://github.com/Arthur-jonathan/parkflow-api">
      <img src="https://img.shields.io/badge/Back--end_Spring_Boot-6DB33F?style=for-the-badge&logo=springboot&logoColor=white" alt="ParkFlow API" />
    </a>
  </p>

  <img src="https://arthur-jonathan.github.io/assets/mobile/parkflow-android.svg" alt="ParkFlow Android Preview" width="100%" />
</div>

---

## Sobre o Aplicativo

O **ParkFlow Android** é o terminal móvel utilizado pelos operadores de pátio para registrar entradas e saídas de veículos, consultar o histórico de tickets e imprimir comprovantes na hora por meio de impressoras térmicas portáteis via **Bluetooth**, comunicando-se em tempo real com o back-end **[parkflow-api](https://github.com/Arthur-jonathan/parkflow-api)**.

## Funcionalidades Principais

- **Entrada de Veículos (`EntradaVeiculoActivity`):** cadastro rápido de placa/categoria, alocação de vaga via REST e impressão imediata do comprovante de entrada.
- **Saída & Tarifação (`SaidaVeiculoActivity`):** encerramento do ticket na API, cálculo automático do tempo de permanência e emissão do recibo final.
- **Histórico Operacional (`HistoricoActivity`):** listagem sincronizada de movimentações ativas e finalizadas.
- **Impressão Térmica Bluetooth (`ConfiguracaoImpressoraActivity` / `ImpressoraHelper`):** pareamento e envio direto de comandos para impressora térmica portátil, além de configuração dinâmica do IP/URL da API via `SharedPreferences`.

## Estrutura do Código

```text
app/src/main/java/br/fatecgru/gesto_de_estacionamento/
├── MainActivity.java                     # Painel principal de operação
├── EntradaVeiculoActivity.java           # Fluxo de check-in de veículos
├── SaidaVeiculoActivity.java             # Fluxo de check-out e cobrança
├── HistoricoActivity.java                # Auditoria de tickets
├── ConfiguracaoImpressoraActivity.java   # Pareamento Bluetooth e endpoint da API
└── data/
    ├── RetrofitClient.java               # Cliente HTTP configurável + modo autônomo local
    ├── TicketApi.java                    # Interface de contratos REST
    ├── Ticket.java / TicketDTO.java      # Modelos de domínio e serialização Gson
    └── Vaga.java
```

## Instalar Direto no Celular Android (`.APK`)

Você pode baixar e instalar o aplicativo real assinado diretamente no seu dispositivo Android (7.0+) — **sem precisar subir o servidor Spring Boot**, pois o APK conta com um **modo autônomo local inteligente** em `RetrofitClient.java` que entra em ação automaticamente quando não há servidor ativo na rede Wi-Fi:

1. Baixe **[ParkFlow-v1.0.apk](https://github.com/Arthur-jonathan/parkflow-android/releases/download/v1.0.0/ParkFlow-v1.0.apk)** na aba **[Releases](https://github.com/Arthur-jonathan/parkflow-android/releases/tag/v1.0.0)**.
2. Abra o arquivo no celular e toque em **Instalar** (se o Play Protect alertar sobre app independente fora da Play Store, toque em *Mais detalhes → Instalar assim mesmo*).

## Como Executar pelo Android Studio

1. Suba o servidor **[parkflow-api](https://github.com/Arthur-jonathan/parkflow-api)** na sua rede local.
2. Abra este projeto no **Android Studio**, sincronize o Gradle e execute em um dispositivo físico (recomendado para testar Bluetooth) ou emulador.
3. Na tela de configurações do app, informe o IP da máquina que está rodando a API.

> Teste também pelo **[Simulador Web Interativo do ParkFlow](https://arthur-jonathan.github.io/demos/parkflow.html)**.

---

<div align="center">
  <sub>Desenvolvido por <strong>Arthur Lima</strong> · <a href="https://arthur-jonathan.github.io/">Portfólio 3D</a> · <a href="https://www.linkedin.com/in/arthur-jonathan-lima/">LinkedIn</a></sub>
</div>
