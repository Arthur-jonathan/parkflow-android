package br.fatecgru.gesto_de_estacionamento.util;

public class FormatadorData {
    
    // Converte de "2026-12-01T11:36:20" para "01/12/2026 11:36"
    public static String formatarParaBR(String dataIso) {
        if (dataIso == null || dataIso.isEmpty()) return "";
        try {
            // O Spring Boot manda no formato ISO-8601, com o "T" separando
            String[] partes = dataIso.split("T");
            if (partes.length == 2) {
                String[] data = partes[0].split("-");
                String[] hora = partes[1].split(":");
                
                // data[0] = ano, data[1] = mes, data[2] = dia
                // hora[0] = HH, hora[1] = mm
                return data[2] + "/" + data[1] + "/" + data[0] + " " + hora[0] + ":" + hora[1];
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return dataIso; // Se falhar na conversão, retorna o original pra não dar crash
    }
}