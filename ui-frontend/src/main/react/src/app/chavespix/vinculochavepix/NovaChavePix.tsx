import { useState } from 'react';
import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Link, useLoaderData, type LoaderFunctionArgs } from 'react-router';
import { useForm } from 'react-hook-form';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import {
  atualizarChaves,
  chavesApi,
  consultaInclusao,
  consultaVinculo,
  baseChaves,
  nomesTipo,
  motivos,
} from './chaves-pix.api';
import type { MotivoOperacao, TipoChavePix } from './chaves-pix.api';
import estilos from './chaves-pix.module.css';

export async function loader({ request }: LoaderFunctionArgs) {
  const url = new URL(request.url);
  const conta = url.searchParams.get('conta')?.trim() ?? '';
  const identificador = url.searchParams.get('vinculo') ?? '';
  if (conta) await clienteConsultas.ensureQueryData(consultaInclusao(conta));
  if (identificador) await clienteConsultas.ensureQueryData(consultaVinculo(identificador));
  return { conta, identificador };
}

interface Campos {
  tipo: TipoChavePix;
  valor: string;
  motivo: MotivoOperacao;
}

export function NovaChavePix() {
  const { conta, identificador } = useLoaderData() as { conta: string; identificador: string };
  if (!conta) return <SemConta />;
  if (identificador) return <ConfirmacaoChavePix conta={conta} identificador={identificador} />;
  return <FormularioNovaChave conta={conta} />;
}

function SemConta() {
  return (
    <main className={estilos['tela']}>
      <header className={estilos['cabecalho']}><h1>Nova chave Pix</h1></header>
      <p className={estilos['alerta']}>Selecione uma conta própria antes de cadastrar uma chave.</p>
      <Link className={estilos['link']} to={`${baseChaves}/pesquisa`}>Voltar às chaves</Link>
    </main>
  );
}

function FormularioNovaChave({ conta }: { conta: string }) {
  const { data } = useSuspenseQuery(consultaInclusao(conta));
  const [requestId, definirRequestId] = useState(() => crypto.randomUUID());
  const [pendente, definirPendente] = useState<string>();
  const [sucesso, definirSucesso] = useState('');
  const { publicar } = useNotificacoes();
  const formulario = useForm<Campos>({
    defaultValues: {
      tipo: 'EMAIL',
      valor: '',
      motivo: 'SOLICITADO_PELO_USUARIO',
    },
  });
  const tipo = formulario.watch('tipo');
  const cadastro = useMutation({
    mutationFn: (campos: Campos) =>
      chavesApi.cadastrar({
        requestId,
        conta,
        tipo: campos.tipo,
        valor:
          campos.tipo === 'ALEATORIA'
            ? null
            : campos.tipo === 'EMAIL'
              ? campos.valor.trim().toLowerCase()
              : campos.valor.trim(),
        motivo: campos.motivo,
      }),
    onSuccess: async (resultado) => {
      await atualizarChaves();
      if (resultado.situacao === 'RECUSADA') {
        definirRequestId(crypto.randomUUID());
        publicar(
          'erro',
          resultado.resultado === 'ChaveJaExiste'
            ? 'Esta chave já possui vínculo ativo no Pix.'
            : resultado.resultado ?? 'O cadastro da chave foi recusado.',
        );
        return;
      }
      if (resultado.situacao === 'EM_PROCESSAMENTO' && resultado.vinculo) {
        definirPendente(resultado.vinculo);
        return;
      }
      if (resultado.resultado === 'PENDENTE_CONFIRMACAO' && resultado.vinculo) {
        definirPendente(resultado.vinculo);
        return;
      }
      definirSucesso(resultado.resultado === 'ATIVA' ? 'Chave cadastrada e ativa.' : 'Solicitação registrada.');
      publicar('sucesso', 'A solicitação de cadastro foi registrada.');
      definirRequestId(crypto.randomUUID());
    },
    onError: (erro) => publicar('erro', mensagemErro(erro)),
  });
  if (pendente)
    return <ConfirmacaoChavePix conta={conta} identificador={pendente} />;
  if (sucesso)
    return (
      <main className={estilos['tela']}>
        <header className={estilos['cabecalho']}><h1>Chaves Pix</h1></header>
        <p className={estilos['resultado']} role="status">{sucesso}</p>
        <Link className={estilos['link']} to={`${baseChaves}/pesquisa?conta=${encodeURIComponent(conta)}`}>Ver minhas chaves</Link>
      </main>
    );
  return (
    <main className={estilos['tela']}>
      <header className={estilos['cabecalho']}>
        <div>
          <h1>Nova chave Pix</h1>
          <p className={estilos['subtitulo']}>Conta {conta} · {data.resumo.tipoPessoa}</p>
        </div>
        <Link className={estilos['link']} to={`${baseChaves}/pesquisa?conta=${encodeURIComponent(conta)}`}>Minhas chaves</Link>
      </header>
      {data.resumo.ativas >= data.resumo.limite ? (
        <p className={estilos['alerta']} role="alert">
          Limite de {data.resumo.limite} chaves ativas atingido. Exclua uma chave antes de cadastrar outra.
        </p>
      ) : (
        <form
          className={`${estilos['painel']} ${estilos['formulario']}`}
          noValidate
          onSubmit={formulario.handleSubmit((campos) => cadastro.mutate(campos))}
        >
          <label>
            Tipo de chave
            <select {...formulario.register('tipo', { required: true })}>
              {data.tipos.map((opcao) => <option value={opcao} key={opcao}>{nomesTipo[opcao]}</option>)}
            </select>
          </label>
          <label>
            Valor da chave
            {tipo === 'ALEATORIA' ? (
              <input value="Será gerada pelo sistema" disabled readOnly />
            ) : (
              <input
                autoComplete="off"
                inputMode={tipo === 'CPF' || tipo === 'CNPJ' || tipo === 'TELEFONE' ? 'text' : undefined}
                {...formulario.register('valor', {
                  required: true,
                  maxLength: tipo === 'EMAIL' ? 77 : tipo === 'CPF' ? 11 : tipo === 'CNPJ' ? 14 : 16,
                  validate: (valor) =>
                    tipo === 'EMAIL'
                      ? !/\s/.test(valor) && /^[^@]+@[^@]+$/.test(valor)
                      : tipo === 'CPF'
                        ? /^\d{11}$/.test(valor)
                        : tipo === 'CNPJ'
                          ? /^[A-Z0-9]{12}\d{2}$/.test(valor)
                          : tipo === 'TELEFONE'
                            ? /^\+[1-9]\d{0,14}$/.test(valor)
                            : true,
                })}
              />
            )}
          </label>
          <label>
            Motivo da operação
            <select {...formulario.register('motivo', { required: true })}>
              {motivos.map((opcao) => <option value={opcao.valor} key={opcao.valor}>{opcao.texto}</option>)}
            </select>
          </label>
          {Object.keys(formulario.formState.errors).length > 0 && (
            <p className={estilos['erro']} role="alert">Confira o formato da chave informada.</p>
          )}
          {(tipo === 'EMAIL' || tipo === 'TELEFONE') && (
            <p className={estilos['metadados']}>
              A chave ficará pendente até você confirmar o código disponível nos avisos da conta.
            </p>
          )}
          {tipo === 'CNPJ' && (
            <p className={estilos['metadados']}>
              Disponível apenas para conta PJ e somente para o CNPJ regular do titular.
            </p>
          )}
          {tipo === 'ALEATORIA' && (
            <p className={estilos['metadados']}>A chave aleatória é gerada pelo sistema no formato UUID versão 4.</p>
          )}
          <button className={estilos['botao']} type="submit" disabled={cadastro.isPending}>
            {cadastro.isPending ? 'Cadastrando…' : 'Cadastrar chave'}
          </button>
        </form>
      )}
    </main>
  );
}

function ConfirmacaoChavePix({ conta, identificador }: { conta: string; identificador: string }) {
  const { data } = useSuspenseQuery(consultaVinculo(identificador));
  const [erro, definirErro] = useState('');
  const formulario = useForm<{ codigo: string }>();
  const confirmar = useMutation({
    mutationFn: ({ codigo }: { codigo: string }) => chavesApi.confirmar(identificador, codigo),
    onSuccess: async () => {
      await atualizarChaves();
      definirErro('Chave confirmada e ativa.');
    },
    onError: (falha) => definirErro(mensagemErro(falha)),
  });
  const reenviar = useMutation({
    mutationFn: () => chavesApi.reenviar(identificador),
    onSuccess: () => definirErro('Um novo código está disponível nos seus avisos.'),
    onError: (falha) => definirErro(mensagemErro(falha)),
  });
  const ativa = data.situacao === 'ATIVA';
  return (
    <main className={estilos['tela']}>
      <header className={estilos['cabecalho']}>
        <div>
          <h1>{ativa ? 'Chave Pix ativa' : 'Confirmar posse do contato'}</h1>
          <p className={estilos['subtitulo']}>Conta {conta} · {nomesTipo[data.chave.tipo]} · {data.chave.valor}</p>
        </div>
      </header>
      {ativa ? (
        <p className={estilos['resultado']} role="status">{erro || 'A chave já está ativa.'}</p>
      ) : (
        <form
          className={`${estilos['painel']} ${estilos['formulario']}`}
          noValidate
          onSubmit={formulario.handleSubmit((dados) => {
            if (!/^\d{6}$/.test(dados.codigo)) {
              definirErro('Informe o código numérico de 6 dígitos.');
              return;
            }
            definirErro('');
            confirmar.mutate(dados);
          })}
        >
          <p>
            Confira o código de 6 dígitos nos{' '}
            <Link to="/contestacoes/contestacao/contestacoes" target="_blank" rel="noopener">
              avisos da sua conta (nova aba)
            </Link>
            {' '}e volte para confirmar a chave.
          </p>
          <label>
            Código de confirmação
            <input inputMode="numeric" maxLength={6} autoComplete="one-time-code" {...formulario.register('codigo', { required: true })} />
          </label>
          {erro && <p className={confirmar.isError ? estilos['erro'] : estilos['resultado']} role="status">{erro}</p>}
          <div className={estilos['acoes']}>
            <button className={estilos['botao']} type="submit" disabled={confirmar.isPending || reenviar.isPending}>Confirmar</button>
            <button className={estilos['secundario']} type="button" disabled={reenviar.isPending || confirmar.isPending} onClick={() => reenviar.mutate()}>
              {reenviar.isPending ? 'Enviando…' : 'Reenviar código'}
            </button>
          </div>
        </form>
      )}
      <Link className={estilos['link']} to={`${baseChaves}/pesquisa?conta=${encodeURIComponent(conta)}`}>Voltar às chaves</Link>
    </main>
  );
}
