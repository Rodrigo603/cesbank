import { useState } from 'react';
import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { Link, type LoaderFunctionArgs, useParams } from 'react-router';
import { Badge, Button, Card, Form, Modal, Table } from 'react-bootstrap';
import { useNotificacoes } from '../../../d5';
import { mensagemErro } from '../../../d5/api';
import { clienteConsultas } from '../../../d5/cliente-consultas';
import { type Acao, type Canal, type Cartao, canais, consultaCartao,
  operarCartao, reais, ROTA_CARTAO, situacoes } from './cartao-api';
import { atualizarConsultasCartao, publicarEventoCartao } from './eventos-cartao';

export const loader = ({ params }: LoaderFunctionArgs) =>
  clienteConsultas.ensureQueryData(consultaCartao(params['identificador'] ?? ''));

type Limites = Cartao['limitesPorCanal'] & { total: string };
type EntradaCompra = { valor: string; canal: Canal; virtual: string; senha: string };
const padraoValor = '[0-9]{1,15}([.,][0-9]{1,2})?';
const normalizar = (valor: string) => valor.replace(',', '.');
const camposLimite = [
  ['total', 'Limite total'], ['presencial', 'Presencial'], ['naoPresencial', 'Não presencial'],
  ['aproximacao', 'Aproximação'],
] as const;
const estadosCompra = { RESERVADA: 'Reservada', CONFIRMADA: 'Confirmada', EXPIRADA: 'Expirada' };

export function DetalheCartao() {
  const { identificador = '' } = useParams();
  const { data: cartao } = useSuspenseQuery(consultaCartao(identificador));
  const { publicar } = useNotificacoes();
  const [cancelamento, mostrarCancelamento] = useState(false);
  const ativacao = useForm<{ senha: string }>();
  const limite = useForm<Limites>({ defaultValues: { ...cartao.limitesPorCanal, total: cartao.limiteTotal } });
  const compra = useForm<EntradaCompra>({ defaultValues: { canal: 'PRESENCIAL', virtual: '', senha: '', valor: '' } });
  const canal = compra.watch('canal');
  const ativos = cartao.virtuais.filter(v => !v.descartado);
  const acao = useMutation({
    gcTime: 0,
    mutationFn: ({ nome, corpo }: { nome: Acao; corpo?: unknown }) => operarCartao(identificador, nome, corpo),
    onSuccess: (atualizado, { nome }) => publicarEventoCartao(
      { tipo: 'alterado', cartao: atualizado, identificador, acao: nome },
      atualizarConsultasCartao,
      ({ cartao: resultado, acao: operacao }) => {
        if (operacao === 'configurar-limites') {
          limite.reset({ ...resultado.limitesPorCanal, total: resultado.limiteTotal });
        }
        if (operacao === 'autorizar-compra') compra.reset();
        if (operacao === 'ativar') ativacao.reset();
      },
      () => mostrarCancelamento(false),
    ),
    onError: (erro: unknown) => {
      publicar('erro', mensagemErro(erro));
      compra.resetField('senha', { defaultValue: '' });
      ativacao.resetField('senha', { defaultValue: '' });
    },
    onSettled: (): void => {
      acao.reset();
    },
  });
  const enviar = (nome: Acao, corpo?: unknown) => acao.mutate({ nome, corpo });

  return (
    <main className="container py-4">
      <Link to={ROTA_CARTAO + '/pesquisa'}>Voltar aos cartões</Link>
      <div className="d-flex align-items-center flex-wrap gap-3 mt-3 mb-3">
        <h1 className="h3 mb-0">Cartão de crédito</h1>
        <Badge bg={cartao.situacao === 'ATIVO' ? 'success' : 'secondary'}>{situacoes[cartao.situacao]}</Badge>
      </div>
      <Card className="mb-4">
        <Card.Body>
          <dl className="row mb-2">
            <dt className="col-sm-3">Limite disponível</dt><dd className="col-sm-9">{reais(cartao.limiteDisponivel)} de {reais(cartao.limiteTotal)}</dd>
            <dt className="col-sm-3">Validade</dt><dd className="col-sm-9">{cartao.validade.split('-').reverse().join('/')}</dd>
            <dt className="col-sm-3">Critério de emissão</dt><dd className="col-sm-9">{cartao.criterioEmissao}</dd>
          </dl>
          <div className="d-flex flex-wrap gap-2">
            {cartao.situacao === 'ATIVO' && <Button variant="outline-primary" disabled={acao.isPending} onClick={() => enviar('bloquear')}>Bloquear</Button>}
            {cartao.situacao === 'BLOQUEADO' && <Button variant="outline-primary" disabled={acao.isPending} onClick={() => enviar('desbloquear')}>Desbloquear</Button>}
            {cartao.situacao !== 'CANCELADO' && <Button variant="outline-danger" disabled={acao.isPending} onClick={() => mostrarCancelamento(true)}>Cancelar cartão</Button>}
          </div>
          {cartao.situacao === 'INATIVO' && (
            <Form className="mt-3" onSubmit={ativacao.handleSubmit(dados => enviar('ativar', dados))}>
              <Form.Group controlId="cartao-ativar-senha" className="mb-3">
                <Form.Label>Nova senha do cartão</Form.Label>
                <Form.Control type="password" inputMode="numeric" autoComplete="new-password" minLength={4}
                  maxLength={4} pattern="[0-9]{4}" required {...ativacao.register('senha', { required: true })} />
                <Form.Text>Use quatro dígitos diferentes, sem sequência nem data de nascimento.</Form.Text>
              </Form.Group>
              <Button type="submit" disabled={acao.isPending}>Ativar cartão</Button>
            </Form>
          )}
        </Card.Body>
      </Card>

      <div className="row g-4 mb-4">
        {cartao.situacao !== 'CANCELADO' && (
          <section className="col-lg-6">
            <h2 className="h5">Limites</h2>
            <Form onSubmit={limite.handleSubmit(dados => enviar('configurar-limites', {
              total: normalizar(dados.total), presencial: normalizar(dados.presencial),
              naoPresencial: normalizar(dados.naoPresencial), aproximacao: normalizar(dados.aproximacao),
            }))}>
              <div className="row g-3">
                {camposLimite.map(([campo, rotulo]) => (
                  <Form.Group key={campo} controlId={'cartao-' + campo} className="col-sm-6">
                    <Form.Label>{rotulo}</Form.Label>
                    <Form.Control required inputMode="decimal" pattern={padraoValor} {...limite.register(campo, { required: true })} />
                  </Form.Group>
                ))}
              </div>
              <Button className="mt-3" type="submit" disabled={acao.isPending}>Salvar limites</Button>
            </Form>
          </section>
        )}
        <section className="col-lg-6">
          <h2 className="h5">Cartões virtuais</h2>
          {cartao.virtuais.length === 0 && <p className="text-body-secondary">Nenhum cartão virtual criado.</p>}
          <ul className="list-group mb-3">
            {cartao.virtuais.map(virtual => (
              <li className="list-group-item d-flex justify-content-between align-items-center" key={virtual.identificador}>
                <span>{virtual.numeroMascarado}</span>
                {virtual.descartado ? <span className="text-body-secondary">Descartado</span> :
                  <Button variant="outline-danger" size="sm" disabled={acao.isPending}
                    onClick={() => enviar('descartar-virtual', { identificador: virtual.identificador })}>Descartar</Button>}
              </li>
            ))}
          </ul>
          {cartao.situacao === 'ATIVO' && <Button variant="outline-primary" disabled={acao.isPending} onClick={() => enviar('criar-virtual')}>Criar cartão virtual</Button>}
        </section>
      </div>
      {cartao.situacao === 'ATIVO' && (
        <section className="mb-4">
          <h2 className="h5">Simular compra</h2>
          <Form onSubmit={compra.handleSubmit(dados => enviar('autorizar-compra', {
            valor: normalizar(dados.valor), canal: dados.canal,
            virtual: dados.canal === 'NAO_PRESENCIAL' ? dados.virtual || null : null,
            senha: dados.canal === 'APROXIMACAO' ? dados.senha || null : null,
          }))}>
            <div className="row g-3 align-items-end">
              <Form.Group controlId="compra-valor" className="col-sm-3">
                <Form.Label>Valor</Form.Label>
                <Form.Control required inputMode="decimal" pattern={padraoValor} {...compra.register('valor', { required: true })} />
              </Form.Group>
              <Form.Group controlId="compra-canal" className="col-sm-3">
                <Form.Label>Canal</Form.Label>
                <Form.Select {...compra.register('canal')}>
                  {Object.entries(canais).map(([valor, rotulo]) => <option key={valor} value={valor}>{rotulo}</option>)}
                </Form.Select>
              </Form.Group>
              {canal === 'NAO_PRESENCIAL' && (
                <Form.Group controlId="compra-virtual" className="col-sm-3">
                  <Form.Label>Cartão para a compra</Form.Label>
                  <Form.Select {...compra.register('virtual')}>
                    <option value="">Cartão físico</option>
                    {ativos.map(v => <option key={v.identificador} value={v.identificador}>{v.numeroMascarado}</option>)}
                  </Form.Select>
                </Form.Group>
              )}
              {canal === 'APROXIMACAO' && (
                <Form.Group controlId="compra-senha" className="col-sm-3">
                  <Form.Label>Senha acima de R$ 200</Form.Label>
                  <Form.Control type="password" autoComplete="off" inputMode="numeric" maxLength={4} {...compra.register('senha')} />
                </Form.Group>
              )}
              <div className="col-auto"><Button type="submit" disabled={acao.isPending}>Reservar limite</Button></div>
            </div>
          </Form>
        </section>
      )}
      <section>
        <h2 className="h5">Autorizações de compra</h2>
        {cartao.compras.length === 0 ? <p className="text-body-secondary">Nenhuma autorização registrada.</p> : (
          <Table responsive striped>
            <thead><tr><th>Valor</th><th>Canal</th><th>Situação</th><th>Vencimento da reserva</th><th>Ação</th></tr></thead>
            <tbody>
              {cartao.compras.map(a => (
                <tr key={a.identificador}>
                  <td>{reais(a.valor)}</td><td>{canais[a.canal]}</td><td>{estadosCompra[a.situacao]}</td>
                  <td>{new Date(a.expiraEm).toLocaleString('pt-BR')}</td>
                  <td>{a.situacao === 'RESERVADA' && (
                    <Form onSubmit={evento => {
                      evento.preventDefault();
                      const estabelecimento = new FormData(evento.currentTarget).get('estabelecimento');
                      if (typeof estabelecimento === 'string' && estabelecimento.trim()) {
                        enviar('confirmar-compra', { identificador: a.identificador, estabelecimento: estabelecimento.trim() });
                      }
                    }}>
                      <Form.Group controlId={`estabelecimento-${a.identificador}`}>
                        <Form.Label>Estabelecimento</Form.Label>
                        <Form.Control name="estabelecimento" size="sm" maxLength={100} required disabled={acao.isPending} />
                      </Form.Group>
                      <Button type="submit" className="mt-2" size="sm" variant="outline-primary" disabled={acao.isPending}>
                        Confirmar compra à vista
                      </Button>
                    </Form>
                  )}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </section>
      <Modal show={cancelamento} onHide={() => mostrarCancelamento(false)}>
        <Modal.Header closeButton><Modal.Title>Cancelar cartão</Modal.Title></Modal.Header>
        <Modal.Body>O cancelamento é definitivo. As reservas existentes continuam válidas até vencerem.</Modal.Body>
        <Modal.Footer>
          <Button variant="secondary" onClick={() => mostrarCancelamento(false)}>Voltar</Button>
          <Button variant="danger" disabled={acao.isPending} onClick={() => enviar('cancelar')}>Confirmar cancelamento</Button>
        </Modal.Footer>
      </Modal>
    </main>
  );
}
