import { useMutation, useQuery, useSuspenseQuery } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { Link, useNavigate } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import {
  formatarValor,
  normalizarValor,
} from '../../operacoesbancarias/transferencia/transferencia.api';
import estilos from '../investimento.module.css';
import { descreverRentabilidade, nomesTipoAtivo } from '../produtoinvestimento/produto.api';
import {
  aplicacaoApi,
  atualizarInvestimentos,
  baseAplicacao,
  consultaInclusaoAplicacao,
  consultaMercado,
  custoEstimado,
  formatarHora,
  formatarPercentual,
} from './aplicacao.api';

export const loader = () => clienteConsultas.ensureQueryData(consultaInclusaoAplicacao);

interface Campos {
  produto: string;
  conta: string;
  valor: string;
  quantidade: string;
}

export function NovaAplicacao() {
  const { data } = useSuspenseQuery(consultaInclusaoAplicacao);
  const { publicar } = useNotificacoes();
  const navegar = useNavigate();
  const produtos = data.produtos.projecoes;
  const contas = data.contas.projecoes.filter((c) => c.ativa);
  const {
    register,
    watch,
    handleSubmit,
    formState: { errors },
  } = useForm<Campos>({
    shouldUnregister: true,
    defaultValues: {
      produto: produtos[0]?.identificador ?? '',
      conta: contas[0]?.identificador ?? '',
      valor: '',
      quantidade: '',
    },
  });
  const produto = produtos.find((p) => p.identificador === watch('produto'));
  const acao = produto?.tipoAtivo === 'ACAO';
  const mercado = useQuery({ ...consultaMercado, enabled: acao });
  const cotacao = mercado.data?.cotacoes.find((c) => c.codigo === produto?.codigoNegociacao);
  const quantidade = Number(watch('quantidade'));
  const quantidadeValida = Number.isInteger(quantidade) && quantidade > 0;
  const aplicar = useMutation({
    mutationFn: aplicacaoApi.aplicar,
    onSuccess: async (r) => {
      await atualizarInvestimentos();
      publicar('sucesso', acao ? 'Compra realizada' : 'Aplicação realizada');
      await navegar(baseAplicacao + '/' + encodeURIComponent(r.identificador) + '/visualizacao');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  return (
    <main className={estilos['tela']}>
      <h1>Nova aplicação</h1>
      <Link to={baseAplicacao + '/pesquisa'}>Meus investimentos</Link>
      <form
        className={estilos['cartao']}
        noValidate
        onSubmit={handleSubmit((d) =>
          aplicar.mutate(
            acao
              ? { produto: d.produto, conta: d.conta, quantidade: Number(d.quantidade) }
              : {
                  produto: d.produto,
                  conta: d.conta,
                  valor: { valor: normalizarValor(d.valor) ?? d.valor, moeda: 'BRL' },
                },
          ),
        )}
      >
        <fieldset className={estilos['campos']} disabled={aplicar.isPending}>
          <label>
            Produto
            <select {...register('produto', { required: true })}>
              {produtos.map((p) => (
                <option key={p.identificador} value={p.identificador}>
                  {p.nome} · {nomesTipoAtivo[p.tipoAtivo]} ·{' '}
                  {descreverRentabilidade(p.tipoRentabilidade, p.taxa)}
                </option>
              ))}
            </select>
          </label>
          {produto && (
            <p>
              Mínimo {formatarValor(produto.aplicacaoMinima)} · liquidez{' '}
              {produto.liquidez === 'DIARIA'
                ? 'diária'
                : `com carência de ${produto.carenciaDias} dias`}
            </p>
          )}
          <label>
            Conta
            <select {...register('conta', { required: true })}>
              {contas.map((c) => (
                <option key={c.identificador} value={c.identificador}>
                  Ag. {c.agencia} · Conta {c.numero} · disponível{' '}
                  {formatarValor(c.saldoDisponivel, c.moeda)}
                </option>
              ))}
            </select>
          </label>
          {acao ? (
            <label>
              Quantidade de ações
              <input
                inputMode="numeric"
                {...register('quantidade', { validate: (v) => /^[1-9][0-9]{0,8}$/.test(v) })}
              />
              {errors.quantidade && (
                <span className={estilos['erroCampo']}>Informe uma quantidade positiva.</span>
              )}
            </label>
          ) : null}
          {acao ? (
            <div className={estilos['cotacaoCompra']} aria-live="polite">
              {cotacao ? (
                <>
                  <span>
                    <span className={estilos['pulso']} aria-hidden="true" /> {cotacao.codigo} agora:{' '}
                    <b>{formatarValor(cotacao.preco)}</b>{' '}
                    <span
                      className={
                        cotacao.variacaoPercentual.startsWith('-')
                          ? estilos['negativo']
                          : estilos['positivo']
                      }
                    >
                      ({cotacao.variacaoPercentual.startsWith('-') ? '▼' : '▲'}{' '}
                      {formatarPercentual(cotacao.variacaoPercentual)}%)
                    </span>
                  </span>
                  <small>
                    {cotacao.reserva
                      ? 'valor de reserva'
                      : `cotação das ${formatarHora(cotacao.atualizadoEm)} · ${cotacao.fonte} · atualiza a cada 30 s`}
                  </small>
                  {quantidadeValida && mercado.data && (
                    <span>
                      Custo estimado: {quantidade} × {formatarValor(cotacao.preco)} + corretagem{' '}
                      {formatarValor(mercado.data.corretagem)} ={' '}
                      <b>
                        {formatarValor(
                          custoEstimado(cotacao.preco, quantidade, mercado.data.corretagem),
                        )}
                      </b>
                    </span>
                  )}
                </>
              ) : (
                <span>Consultando a cotação…</span>
              )}
            </div>
          ) : (
            <label>
              Valor (R$)
              <input
                inputMode="decimal"
                {...register('valor', {
                  validate: (v) => {
                    const n = normalizarValor(v);
                    return !!n && !/^0+\.00$/.test(n);
                  },
                })}
              />
              {errors.valor && (
                <span className={estilos['erroCampo']}>Informe um valor positivo.</span>
              )}
            </label>
          )}
        </fieldset>
        <div className={estilos['acoes']}>
          <button type="submit" disabled={aplicar.isPending || !produto || contas.length === 0}>
            {acao ? 'Comprar' : 'Aplicar'}
          </button>
        </div>
      </form>
    </main>
  );
}
