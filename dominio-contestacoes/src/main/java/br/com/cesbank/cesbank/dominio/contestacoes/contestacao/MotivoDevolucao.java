package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.time.LocalDateTime;
import java.util.Objects;

/** Motivos codificados da devolução (Anexo A.5), cada um com a sua estratégia de prazos (F012, RN008 e RN009). */
public enum MotivoDevolucao {
	MD06("Pedida pelo usuário recebedor", new DevolucaoPadraoStrategy()),
	BE08("Falha operacional da instituição", new DevolucaoFalhaOperacionalStrategy()),
	FR01("Fundada suspeita de fraude", new DevolucaoPadraoStrategy());

	private final String descricao;
	private final IPrazoDevolucaoStrategy estrategia;

	MotivoDevolucao(String descricao, IPrazoDevolucaoStrategy estrategia) {
		this.descricao = Objects.requireNonNull(descricao);
		this.estrategia = Objects.requireNonNull(estrategia);
	}

	public String getDescricao() {
		return descricao;
	}

	public PrazosDevolucao calcularPrazos(LocalDateTime referencia) {
		return estrategia.calcular(referencia);
	}
}
