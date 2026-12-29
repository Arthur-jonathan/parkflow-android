# ParkFlow Android — Aplicativo de Gestão de Estacionamento

Aplicativo Android nativo desenvolvido em **Java (Android Studio)** que consome a API REST **[parkflow-api](https://github.com/Arthur-jonathan/parkflow-api)** via **Retrofit2** para controle de pátio em tempo real, com suporte a **impressora térmica Bluetooth**.

> **Back-end integrado:** [parkflow-api](https://github.com/Arthur-jonathan/parkflow-api) (Spring Boot + MySQL)  
> **Portfólio 3D Interativo:** [arthur-jonathan.github.io](https://arthur-jonathan.github.io/)

## Funcionalidades
- Registro de entrada e saída de veículos com consulta à API REST.
- Histórico completo de movimentações e tickets.
- Configuração dinâmica do endereço do servidor via `SharedPreferences`.
- Integração com impressora térmica Bluetooth (`ImpressoraHelper` e `ConfiguracaoImpressoraActivity`).

## Tecnologias
- Android Studio (Java)
- Retrofit2 + Gson
- Bluetooth / Impressão Térmica
- Arquitetura em camadas (Activities, Data/API, Util)
