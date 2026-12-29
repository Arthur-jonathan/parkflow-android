$body = @{
    placa = "TESTE99"
    modelo = "Carro"
    cor = "Preto"
    idVaga = 23
}
Invoke-RestMethod -Uri "http://localhost:8080/tickets/entrada" -Method Post -Body ($body | ConvertTo-Json) -ContentType "application/json"