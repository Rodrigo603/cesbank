import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Fragment, useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link } from 'react-router';
import { mensagemErro } from '../../../d5';
import { Relogio } from '../../demonstracao/Relogio';
import estilos from '../cartoes.module.css';
import { formatarCiclo, formatarData, formatarMoeda, vencimentoDoCiclo } from '../formatacao';
import {
  atualizarCompras,
  compraCartaoApi,
  consultaCompra,
  consultaCompras,
  type Canal,
  type Compra,
  type OpcaoParcelamento,
  type Parcela,
} from './compra-cartao.api';
export { carregarCompra as loader } from './compra-cartao.api';

interface Formulario {
  estabelecimento: string;
  valor: string;
  taxaMensal: string;
  canal: Canal;
}

const CANAIS: { valor: Canal; rotulo: string }[] = [
  { valor: 'PRESENCIAL', rotulo: 'Presencial' },
  { valor: 'NAO_PRESENCIAL', rotulo: 'Não presencial (internet)' },
  { valor: 'APROXIMACAO', rotulo: 'Aproximação' },
];

const SITUACOES: Record<string, string> = {
  INATIVO: 'Inativo',
  ATIVO: 'Ativo',
  BLOQUEADO: 'Bloqueado',
  CANCELADO: 'Cancelado',
};

function descreverParcelamento(quantidade: number, valorParcela: number | string) {
  return quantidade === 1 ? 'À vista' : `${quantidade}x de ${formatarMoeda(valorParcela)}`;
}

/** F011, RN001 e RN003: simular o parcelamento, comprar e ver as parcelas nos seus ciclos. */
export function CompraCartao() {
  const { data: dados } = useSuspenseQuery(consultaCompra);
  const { data: lista } = useSuspenseQuery(consultaCompras);
  const [indiceCartao, definirIndiceCartao] = useState(0);
  const [opcoes, definirOpcoes] = useState<OpcaoParcelamento[]>([]);
  const [quantidade, definirQuantidade] = useState(1);
  const [erro, definirErro] = useState('');
  const [realizada, definirRealizada] = useState<Compra>();
  const [abertas, definirAbertas] = useState<string[]>([]);
  const [avisoCompras, definirAvisoCompras] = useState('');
  const [erroCompras, definirErroCompras] = useState('');

  const antecipacao = useMutation({
    mutationFn: ({ compra, parcela }: { compra: string; parcela: Parcela }) =>
      compraCartaoApi.antecipar(compra, parcela.numero),
    onMutate: () => {
      definirAvisoCompras('');
      definirErroCompras('');
    },
    onSuccess: async (_compra, { parcela }) => {
      definirAvisoCompras(
        `Parcela ${parcela.numero}/${parcela.quantidade} antecipada: saíram da sua conta ` +
          `${formatarMoeda(parcela.principal)} e economizou ${formatarMoeda(parcela.encargos)} de juros. ` +
          'O limite já foi liberado.',
      );
      await atualizarCompras();
    },
    onError: (e) => definirErroCompras(mensagemErro(e)),
  });

  function alternar(identificador: string) {
    definirAbertas((atuais) =>
      atuais.includes(identificador)
        ? atuais.filter((id) => id !== identificador)
        : [...atuais, identificador],
    );
  }

  const {
    register,
    handleSubmit,
    getValues,
    formState: { errors },
  } = useForm<Formulario>({
    defaultValues: { estabelecimento: '', valor: '', taxaMensal: '0', canal: 'PRESENCIAL' },
  });

  const cartao = dados.cartoes[indiceCartao];
  const compras = lista.resultado.projecoes;

  const simulacao = useMutation({
    mutationFn: (f: Formulario) => compraCartaoApi.simular(f.valor, f.taxaMensal),
    onMutate: () => {
      definirErro('');
      definirRealizada(undefined);
    },
    onSuccess: (resultado) => {
      definirOpcoes(resultado);
      definirQuantidade(1);
    },
    onError: (e) => definirErro(mensagemErro(e)),
  });

  const compra = useMutation({
    mutationFn: () => {
      const f = getValues();
      return compraCartaoApi.comprar({
        ...f,
        cartaoCredito: cartao!.identificador,
        quantidadeParcelas: quantidade,
      });
    },
    onMutate: () => definirErro(''),
    onSuccess: async (nova) => {
      definirRealizada(nova);
      definirOpcoes([]);
      await atualizarCompras();
    },
    onError: (e) => definirErro(mensagemErro(e)),
  });

  const escolhida = opcoes.find((opcao) => opcao.quantidade === quantidade);

  return (
    <main className={estilos['tela']}>
      <h1>Compras no cartão</h1>
      <p>
        Simule o parcelamento antes de comprar. Compras até o dia 25 entram na fatura do mês; depois
        disso, na do mês seguinte.
      </p>
      <nav className={estilos['navegacao']}>
        <Link to="/inicio">Início</Link>
        <Link to="/cartoes/fatura/faturas">Faturas</Link>
      </nav>

      {!cartao ? (
        <div className={estilos['vazio']}>Você ainda não tem cartão de crédito.</div>
      ) : (
        <>
          <section className={estilos['limite']} aria-label="Limite do cartão">
            {dados.cartoes.length > 1 && (
              <label>
                Cartão
                <select
                  value={indiceCartao}
                  onChange={(e) => definirIndiceCartao(Number(e.target.value))}
                >
                  {dados.cartoes.map((c, i) => (
                    <option key={c.identificador} value={i}>
                      Conta {c.conta} · final {c.identificador.slice(-4)}
                    </option>
                  ))}
                </select>
              </label>
            )}
            <span>Limite disponível</span>
            <strong className={estilos['destaque']}>
              {formatarMoeda(cartao.limiteDisponivel)}
            </strong>
            <dl className={estilos['composicao']}>
              <div>
                <dt>Limite total</dt>
                <dd>{formatarMoeda(cartao.limiteTotal)}</dd>
              </div>
              <div>
                <dt>Em uso (faturas e parcelas)</dt>
                <dd>{formatarMoeda(cartao.limiteUtilizado)}</dd>
              </div>
              <div>
                <dt>Fatura aberta</dt>
                <dd>
                  {formatarCiclo(dados.cicloAtual)} · vence {formatarData(dados.dataVencimento)}
                </dd>
              </div>
              <div>
                <dt>Situação do cartão</dt>
                <dd>
                  <span
                    className={`${estilos['estado']} ${cartao.situacao === 'ATIVO' ? estilos['ativo'] : estilos['inativo']}`}
                  >
                    {SITUACOES[cartao.situacao]}
                  </span>
                </dd>
              </div>
            </dl>
          </section>

          <div className={estilos['grade']}>
            <form
              className={estilos['cartao']}
              noValidate
              onSubmit={handleSubmit((f) => simulacao.mutate(f))}
            >
              <h2>Nova compra</h2>
              <div className={estilos['campos']}>
                <label className={estilos['inteiro']}>
                  Estabelecimento
                  <input {...register('estabelecimento', { required: true, maxLength: 100 })} />
                </label>
                <label>
                  Valor da compra (R$)
                  <input
                    inputMode="decimal"
                    {...register('valor', {
                      required: true,
                      pattern: /^\d{1,13}([.,]\d{1,2})?$/,
                      onChange: () => definirOpcoes([]),
                    })}
                  />
                </label>
                <label>
                  Juros do parcelamento (% ao mês)
                  <input
                    inputMode="decimal"
                    {...register('taxaMensal', {
                      required: true,
                      pattern: /^\d{1,2}([.,]\d{1,2})?$/,
                      onChange: () => definirOpcoes([]),
                    })}
                  />
                </label>
                <label className={estilos['inteiro']}>
                  Canal
                  <select {...register('canal')}>
                    {CANAIS.map((c) => (
                      <option key={c.valor} value={c.valor}>
                        {c.rotulo}
                      </option>
                    ))}
                  </select>
                </label>
              </div>
              {Object.keys(errors).length > 0 && (
                <p role="alert" className={estilos['erro']}>
                  Informe o estabelecimento, um valor com até 2 casas decimais e os juros ao mês (0
                  para sem juros).
                </p>
              )}
              {erro && (
                <p role="alert" className={estilos['erro']}>
                  {erro}
                </p>
              )}
              {realizada && (
                <p role="status" className={estilos['sucesso']}>
                  Compra em {realizada.estabelecimento} registrada:{' '}
                  {descreverParcelamento(realizada.parcelas.length, realizada.parcelas[0]!.valor)},
                  primeira parcela na fatura de {formatarCiclo(realizada.parcelas[0]!.ciclo)}.
                </p>
              )}
              <div className={estilos['acoes']}>
                <button type="submit" disabled={simulacao.isPending || cartao.situacao !== 'ATIVO'}>
                  {simulacao.isPending ? 'Calculando…' : 'Simular parcelamento'}
                </button>
              </div>
            </form>

            <section className={estilos['cartao']} aria-label="Opções de parcelamento">
              <h2>Parcelamento</h2>
              {opcoes.length === 0 ? (
                <div className={estilos['vazio']}>
                  Simule a compra para ver as opções de 1 a 12 parcelas.
                </div>
              ) : (
                <>
                  <div className={estilos['rolagem']}>
                    <table>
                      <thead>
                        <tr>
                          <th></th>
                          <th>Parcelas</th>
                          <th className={estilos['numero']}>Juros</th>
                          <th className={estilos['numero']}>Total</th>
                        </tr>
                      </thead>
                      <tbody>
                        {opcoes.map((opcao) => (
                          <tr
                            key={opcao.quantidade}
                            className={
                              opcao.quantidade === quantidade ? estilos['escolhida'] : undefined
                            }
                          >
                            <td>
                              <input
                                type="radio"
                                name="quantidade"
                                aria-label={`${opcao.quantidade} parcelas`}
                                checked={opcao.quantidade === quantidade}
                                onChange={() => definirQuantidade(opcao.quantidade)}
                              />
                            </td>
                            <td>{descreverParcelamento(opcao.quantidade, opcao.valorParcela)}</td>
                            <td className={estilos['numero']}>{formatarMoeda(opcao.encargos)}</td>
                            <td className={estilos['numero']}>{formatarMoeda(opcao.total)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  <div className={estilos['acoes']}>
                    <button
                      type="button"
                      disabled={compra.isPending || !escolhida}
                      onClick={() => compra.mutate()}
                    >
                      {compra.isPending
                        ? 'Confirmando…'
                        : `Confirmar compra: ${escolhida ? descreverParcelamento(escolhida.quantidade, escolhida.valorParcela) : ''}`}
                    </button>
                  </div>
                </>
              )}
            </section>
          </div>
        </>
      )}

      <section className={estilos['cartao']} aria-label="Minhas compras">
        <h2>Minhas compras</h2>
        {erroCompras && (
          <p role="alert" className={estilos['erro']}>
            {erroCompras}
          </p>
        )}
        {avisoCompras && (
          <p role="status" className={estilos['sucesso']}>
            {avisoCompras}
          </p>
        )}
        {compras.length === 0 ? (
          <div className={estilos['vazio']}>Nenhuma compra no cartão ainda.</div>
        ) : (
          <div className={estilos['rolagem']}>
            <table>
              <thead>
                <tr>
                  <th>Data</th>
                  <th>Estabelecimento</th>
                  <th>Parcelamento</th>
                  <th className={estilos['numero']}>Valor</th>
                  <th className={estilos['numero']}>Total com juros</th>
                  <th>Parcelas por fatura</th>
                </tr>
              </thead>
              <tbody>
                {compras.map((c) => {
                  const aberta = abertas.includes(c.identificador);
                  return (
                    <Fragment key={c.identificador}>
                      <tr>
                        <td>{formatarData(c.dataCompra)}</td>
                        <td>
                          {c.estabelecimento}
                          <br />
                          {c.contestacao ? (
                            <span className={estilos['estado']}>
                              Em contestação: {c.contestacao}
                            </span>
                          ) : (
                            <Link
                              className={estilos['contestar']}
                              to={`/contestacoes/contestacao/contestacoes?compra=${c.identificador}`}
                            >
                              Contestar
                            </Link>
                          )}
                        </td>
                        <td>{descreverParcelamento(c.quantidadeParcelas, c.parcelas[0]!.valor)}</td>
                        <td className={estilos['numero']}>{formatarMoeda(c.valor)}</td>
                        <td className={estilos['numero']}>{formatarMoeda(c.total)}</td>
                        <td>
                          <button
                            type="button"
                            className={estilos['ligacao']}
                            aria-expanded={aberta}
                            onClick={() => alternar(c.identificador)}
                          >
                            {formatarCiclo(c.parcelas[0]!.ciclo)}
                            {c.parcelas.length > 1 &&
                              ` a ${formatarCiclo(c.parcelas[c.parcelas.length - 1]!.ciclo)}`}
                          </button>
                        </td>
                      </tr>
                      {aberta && (
                        <tr className={estilos['detalhe']}>
                          <td colSpan={6}>
                            <table className={estilos['parcelas']}>
                              <thead>
                                <tr>
                                  <th>Parcela</th>
                                  <th>Fatura</th>
                                  <th>Vencimento</th>
                                  <th className={estilos['numero']}>Principal</th>
                                  <th className={estilos['numero']}>Juros</th>
                                  <th className={estilos['numero']}>Valor</th>
                                  <th>Antecipação</th>
                                </tr>
                              </thead>
                              <tbody>
                                {c.parcelas.map((p) => (
                                  <tr key={p.numero}>
                                    <td>
                                      {p.numero}/{p.quantidade}
                                    </td>
                                    <td>{formatarCiclo(p.ciclo)}</td>
                                    <td>{vencimentoDoCiclo(p.ciclo)}</td>
                                    <td className={estilos['numero']}>
                                      {formatarMoeda(p.principal)}
                                    </td>
                                    <td className={estilos['numero']}>
                                      {formatarMoeda(p.encargos)}
                                    </td>
                                    <td className={estilos['numero']}>{formatarMoeda(p.valor)}</td>
                                    <td>
                                      {p.antecipada && p.antecipadaEm ? (
                                        `Antecipada em ${formatarData(p.antecipadaEm)}`
                                      ) : p.ciclo >= dados.cicloAtual ? (
                                        <button
                                          type="button"
                                          className={estilos['ligacao']}
                                          disabled={antecipacao.isPending}
                                          onClick={() =>
                                            antecipacao.mutate({
                                              compra: c.identificador,
                                              parcela: p,
                                            })
                                          }
                                        >
                                          Antecipar por {formatarMoeda(p.principal)}
                                        </button>
                                      ) : (
                                        'Já faturada'
                                      )}
                                    </td>
                                  </tr>
                                ))}
                              </tbody>
                            </table>
                          </td>
                        </tr>
                      )}
                    </Fragment>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <Relogio />
    </main>
  );
}
