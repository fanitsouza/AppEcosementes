package edu.ifam.br.ecosemente.dto;

import java.util.List;

public final class SyncDTO {

    private SyncDTO() {
    }

    public static class Requisicao {
        private final String dispositivo;
        private final List<Matriz> matrizes;
        private final List<String> excluidas;

        public Requisicao(String dispositivo, List<Matriz> matrizes, List<String> excluidas) {
            this.dispositivo = dispositivo;
            this.matrizes = matrizes;
            this.excluidas = excluidas;
        }
    }

    public static class Matriz {
        private final String uuid;
        private final String nome;
        private final String nomeCientifico;
        private final Integer tempoMedioColheita;
        private final String epocaInicio;
        private final String epocaFim;
        private final String tipoCultivo;
        private final String tamanhoPorte;
        private final Double latitude;
        private final Double longitude;
        private final String atualizadoEm;

        public Matriz(String uuid, String nome, String nomeCientifico, Integer tempoMedioColheita,
                      String epocaInicio, String epocaFim, String tipoCultivo, String tamanhoPorte,
                      Double latitude, Double longitude, String atualizadoEm) {
            this.uuid = uuid;
            this.nome = nome;
            this.nomeCientifico = nomeCientifico;
            this.tempoMedioColheita = tempoMedioColheita;
            this.epocaInicio = epocaInicio;
            this.epocaFim = epocaFim;
            this.tipoCultivo = tipoCultivo;
            this.tamanhoPorte = tamanhoPorte;
            this.latitude = latitude;
            this.longitude = longitude;
            this.atualizadoEm = atualizadoEm;
        }

        public String getUuid() { return uuid; }
        public String getAtualizadoEm() { return atualizadoEm; }
    }

    public static class Resposta {
        private int recebidas;
        private int criadas;
        private int atualizadas;
        private int ignoradas;
        private int erros;
        private int excluidas;
        private String sincronizadoEm;
        private List<Resultado> resultados;
        private List<String> exclusoesConfirmadas;

        public int getRecebidas() { return recebidas; }
        public int getCriadas() { return criadas; }
        public int getAtualizadas() { return atualizadas; }
        public int getIgnoradas() { return ignoradas; }
        public int getErros() { return erros; }
        public String getSincronizadoEm() { return sincronizadoEm; }
        public List<Resultado> getResultados() { return resultados; }
        public int getExcluidas() { return excluidas; }
        public List<String> getExclusoesConfirmadas() { return exclusoesConfirmadas; }
    }

    public static class Resultado {
        private String uuid;
        private Long id;
        private String situacao;
        private String mensagem;

        public String getUuid() { return uuid; }
        public Long getId() { return id; }
        public String getSituacao() { return situacao; }
        public String getMensagem() { return mensagem; }
    }

    public static class Status {
        private String ultimaSincronizacao;
        private String dispositivo;
        private long totalMatrizes;
        private boolean contaEcoSemente;

        public String getUltimaSincronizacao() { return ultimaSincronizacao; }
        public String getDispositivo() { return dispositivo; }
        public long getTotalMatrizes() { return totalMatrizes; }
        public boolean isContaEcoSemente() { return contaEcoSemente; }
    }
}
