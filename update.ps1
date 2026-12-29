for ($i=1; $i -le 20; $i++) {
    $body = @{codigo="Vaga $i"}
    Invoke-RestMethod -Uri "http://localhost:8080/vagas" -Method Post -Body ($body | ConvertTo-Json) -ContentType "application/json"
}