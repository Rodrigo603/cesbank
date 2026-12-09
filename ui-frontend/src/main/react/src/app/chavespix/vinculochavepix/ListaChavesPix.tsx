import { useState } from 'react';
import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Link, useLoaderData, useNavigate, type LoaderFunctionArgs } from 'react-router';
import { useForm } from 'react-hook-form';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import {
  atualizarChaves,
  chavesApi,
  consultaInclusao,
  consultaVinculos,
  baseChaves,
  nomesTipo,
  motivos,
  valorMascarado,
  dataHoraLegivel,
} from './chaves-pix.api';
import type {
  MotivoOperacao,
  FiltroSituacao,
  ProjecaoVinculo,
  ResultadoConsulta,
  TipoChavePix,
} from './chaves-pix.api';
import estilos from './chaves-pix.module.css';
import { consultaContas } from '../../operacoesbancarias/contabancaria/conta-bancaria.api';

export async function loader({ request }: LoaderFunctionArgs) {
  const conta = new URL(request.url).searchParams.get('conta')?.trim() ?? '';
  if (!conta) return { conta: null };
  await clienteConsultas.ensureQueryData(consultaInclusao(conta));
  await clienteConsultas.ensureQueryData(consultaVinculos(conta));
  return { conta };
}

export function ListaChavesPix() {
  const { conta } = useLoaderData() as { conta: string | null };
  const navegar = useNavigate();
  const { data: contas } = useSuspenseQuery(consultaContas);
  const { register, handleSubmit, formState: { errors } } = useForm<{ conta: string }>();
  if (!conta) {
    const contasAtivas = contas.contas.filter((item) => item.ativa);
    return (
      <main className={estilos['tela']}>
        <header className={estilos['cabecalho']}>
          <div>
            <h1>Chaves Pix</h1>
            <p className={estilos['subtitulo']}>Selecione uma conta própria para consultar os vínculos.</p>
          </div>
        </header>
        {contasAtivas.length === 0 ? (
          <p className={estilos['alerta']} role="alert">Nenhuma conta própria ativa foi encontrada.</p>
        ) : (
          <form
            className={`${estilos['painel']} ${estilos['formulario']}`}
            onSubmit={handleSubmit(({ conta: valor }) =>
              navegar(`${baseChaves}/pesquisa?conta=${encodeURIComponent(valor)}`),
            )}
          >
            <label>
              Conta própria
              <select defaultValue="" {...register('conta', { required: true })}>
                <option value="" disabled>Selecione uma conta</option>
                {contasAtivas.map((item) => (
                  <option value={item.identificador} key={item.identificador}>
                    Agência {item.agencia} · Conta {item.numero} ({item.tipoConta})
                  </option>
                ))}
              </select>
            </label>
            {errors.conta && <p className={estilos['erro']} role="alert">Selecione uma conta.</p>}
            <button className={estilos['botao']} type="submit">Continuar</button>
          </form>
        )}
      </main>
    );
  }
  return <PainelChaves conta={conta} />;
}

function PainelChaves({ conta }: { conta: string }) {
  const [situacao, definirSituacao] = useState<FiltroSituacao>('VIGENTES');
  const [pagina, definirPagina] = useState(0);
  const [excluir, definirExclusao] = useState<ProjecaoVinculo>();
  const [resultadoConsulta, definirResultadoConsulta] = useState<ResultadoConsulta>();
  const { data: inclusao } = useSuspenseQuery(consultaInclusao(conta));
  const { data } = useSuspenseQuery(consultaVinculos(conta, situacao, pagina));
  const { publicar } = useNotificacoes();
  const { register, handleSubmit, reset } = useForm<{ tipo: TipoChavePix; valor: string }>({
    defaultValues: { tipo: 'EMAIL', valor: '' },
  });
  const exclusao = useMutation({
    mutationFn: ({ identificador, motivo }: { identificador: string; motivo: MotivoOperacao }) =>
      chavesApi.excluir(identificador, crypto.randomUUID(), motivo),
    onSuccess: async () => {
      definirExclusao(undefined);
      await atualizarChaves();
      publicar('sucesso', 'A chave foi excluída e seu histórico foi preservado.');
    },
    onError: (erro) => publicar('erro', mensagemErro(erro)),
  });
  const consulta = useMutation({
    mutationFn: ({ tipo, valor }: { tipo: TipoChavePix; valor: string }) =>
      chavesApi.consultar(tipo, valor),
    onSuccess: definirResultadoConsulta,
    onError: (erro) => {
      definirResultadoConsulta(undefined);
      publicar('erro', mensagemErro(erro));
    },
  });
  const totalPaginas = Math.max(1, Math.ceil(data.resultado.total / 20));
  const itens = data.resultado.projecoes;
  return (
    <main className={estilos['tela']}>
      <header className={estilos['cabecalho']}>
        <div>
          <h1>Chaves Pix</h1>
          <p className={estilos['subtitulo']}>Conta {conta} · Vínculos do titular autenticado</p>
        </div>
        <Link className={estilos['link']} to={`${baseChaves}/inclusao?conta=${encodeURIComponent(conta)}`}>
          Cadastrar chave
        </Link>
      </header>
      <div className={estilos['resumo']}>
        <span>Conta {inclusao.resumo.tipoPessoa}</span>
        <span>{inclusao.resumo.ativas} de {inclusao.resumo.limite} chaves ativas</span>
      </div>
      {inclusao.resumo.ativas >= inclusao.resumo.limite && (
        <p className={estilos['alerta']} role="status">
          Limite de chaves ativas atingido. Exclua um vínculo para cadastrar outra chave.
        </p>
      )}
      <div className={estilos['grade']}>
        <section className={estilos['painel']}>
          <div className={estilos['acoes']}>
            <h2>Minhas chaves</h2>
            <button
              className={estilos['secundario']}
              type="button"
              onClick={() => { definirSituacao(situacao === 'EXCLUIDA' ? 'VIGENTES' : 'EXCLUIDA'); definirPagina(0); }}
            >
              {situacao === 'EXCLUIDA' ? 'Ver ativas e pendentes' : 'Ver histórico excluído'}
            </button>
          </div>
          {itens.length === 0 ? (
            <p className={estilos['vazio']}>
              {situacao === 'EXCLUIDA' ? 'Nenhuma chave excluída nesta conta.' : 'Você ainda não tem chaves nesta conta.'}
            </p>
          ) : (
            <ul className={estilos['lista']}>
              {itens.map((item) => (
                <li className={estilos['item']} key={item.identificador}>
                  <div>
                    <strong>{nomesTipo[item.tipo]}</strong>
                    <span className={`${estilos['estado']} ${item.situacao === 'PENDENTE_CONFIRMACAO' ? estilos['estadoPendente'] : ''}`}>
                      {item.situacao === 'ATIVA' ? 'Ativa' : item.situacao === 'EXCLUIDA' ? 'Excluída' : 'Aguardando confirmação'}
                    </span>
                    <p className={estilos['valor']}>{valorMascarado(item.tipo, item.valor)}</p>
                    <p className={estilos['metadados']}>
                      Cadastrada {dataHoraLegivel(item.criadoEm)}
                      {item.excluidoEm && ` · Excluída ${dataHoraLegivel(item.excluidoEm)}`}
                    </p>
                    {item.motivoExclusao && <p className={estilos['metadados']}>Motivo: {motivos.find((m) => m.valor === item.motivoExclusao)?.texto}</p>}
                  </div>
                  <div className={estilos['acoes']}>
                    {item.situacao === 'PENDENTE_CONFIRMACAO' && (
                      <Link className={estilos['link']} to={`${baseChaves}/inclusao?conta=${encodeURIComponent(conta)}&vinculo=${encodeURIComponent(item.identificador)}`}>
                        Confirmar contato
                      </Link>
                    )}
                    {item.situacao === 'ATIVA' && (
                      <button className={estilos['secundario']} type="button" onClick={() => definirExclusao(item)}>
                        Excluir
                      </button>
                    )}
                  </div>
                </li>
              ))}
            </ul>
          )}
          <nav className={estilos['acoes']} aria-label="Paginação de chaves">
            <button className={estilos['secundario']} disabled={pagina === 0} onClick={() => definirPagina(pagina - 1)}>Anterior</button>
            <span>Página {pagina + 1} de {totalPaginas}</span>
            <button className={estilos['secundario']} disabled={pagina + 1 >= totalPaginas} onClick={() => definirPagina(pagina + 1)}>Próxima</button>
          </nav>
        </section>
        <section className={estilos['painel']}>
          <h2>Consultar chave de terceiro</h2>
          <form
            className={estilos['formulario']}
            onSubmit={handleSubmit((dados) => {
              definirResultadoConsulta(undefined);
              consulta.mutate({ tipo: dados.tipo, valor: dados.valor.trim() });
              reset({ ...dados, valor: '' });
            })}
          >
            <label>
              Tipo de chave
              <select {...register('tipo', { required: true })}>
                {inclusao.tipos.map((tipo) => <option value={tipo} key={tipo}>{nomesTipo[tipo]}</option>)}
              </select>
            </label>
            <label>
              Chave Pix
              <input autoComplete="off" {...register('valor', { required: true })} />
            </label>
            <button className={estilos['botao']} type="submit" disabled={consulta.isPending}>
              {consulta.isPending ? 'Consultando…' : 'Consultar'}
            </button>
          </form>
          {resultadoConsulta && <ResultadoTerceiro resultado={resultadoConsulta} />}
        </section>
      </div>
      {excluir && (
        <DialogoExclusao
          item={excluir}
          ocupado={exclusao.isPending}
          confirmar={(motivo) => exclusao.mutate({ identificador: excluir.identificador, motivo })}
          cancelar={() => definirExclusao(undefined)}
        />
      )}
    </main>
  );
}

function ResultadoTerceiro({ resultado }: { resultado: ResultadoConsulta }) {
  return (
    <dl className={estilos['resultado']}>
      <dt>Nome do titular</dt><dd>{resultado.nomeMascarado}</dd>
      <dt>Documento</dt><dd>{resultado.documentoMascarado}</dd>
      <dt>Instituição</dt><dd>{resultado.instituicao}</dd>
      <dt>Tipo de conta</dt><dd>{resultado.tipoConta}</dd>
    </dl>
  );
}

function DialogoExclusao({
  item,
  ocupado,
  confirmar,
  cancelar,
}: {
  item: ProjecaoVinculo;
  ocupado: boolean;
  confirmar: (motivo: MotivoOperacao) => void;
  cancelar: () => void;
}) {
  const { register, handleSubmit } = useForm<{ motivo: MotivoOperacao }>({
    defaultValues: { motivo: 'SOLICITADO_PELO_USUARIO' },
  });
  return (
    <div className={estilos['modal']}>
      <section className={estilos['modalConteudo']} role="dialog" aria-modal="true" aria-labelledby="confirmar-exclusao">
        <h2 id="confirmar-exclusao">Excluir chave Pix</h2>
        <p>Ao excluir {nomesTipo[item.tipo]} {valorMascarado(item.tipo, item.valor)}, o vínculo anterior será preservado no histórico.</p>
        <form className={estilos['formulario']} onSubmit={handleSubmit(({ motivo }) => confirmar(motivo))}>
          <label>
            Motivo da operação
            <select {...register('motivo', { required: true })}>
              {motivos.map((opcao) => <option key={opcao.valor} value={opcao.valor}>{opcao.texto}</option>)}
            </select>
          </label>
          <div className={estilos['acoes']}>
            <button className={estilos['botao']} type="submit" disabled={ocupado}>Confirmar exclusão</button>
            <button className={estilos['secundario']} type="button" disabled={ocupado} onClick={cancelar}>Voltar</button>
          </div>
        </form>
      </section>
    </div>
  );
}
