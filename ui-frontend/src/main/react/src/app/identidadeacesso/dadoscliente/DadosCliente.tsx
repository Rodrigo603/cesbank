import { useState } from 'react';
import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Button, Card, Form } from 'react-bootstrap';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import { consultaDados, dadosApi } from './dados-cliente.api';

export const loader = () => clienteConsultas.ensureQueryData(consultaDados());

export function DadosCliente() {
  const { data } = useSuspenseQuery(consultaDados());
  const { publicar } = useNotificacoes();
  const [atual, setAtual] = useState('');
  const [nova, setNova] = useState('');
  const [tipo, setTipo] = useState('EMAIL');
  const [valor, setValor] = useState('');
  const [codigo, setCodigo] = useState('');
  const senha = useMutation({
    mutationFn: () => dadosApi.senha({ senhaAtual: atual, novaSenha: nova, canal: 'WEB' }),
    onSuccess: () => {
      setAtual('');
      setNova('');
      publicar('sucesso', 'Senha alterada.');
    },
    onError: (erro) => publicar('erro', mensagemErro(erro)),
  });
  const contato = useMutation({
    mutationFn: () => dadosApi.contato({ tipo, valor, canal: 'WEB' }),
    onSuccess: () => publicar('sucesso', 'Código enviado para a caixa de notificações.'),
    onError: (erro) => publicar('erro', mensagemErro(erro)),
  });
  const confirmar = useMutation({
    mutationFn: () => dadosApi.confirmar(codigo),
    onSuccess: async () => {
      setCodigo('');
      setValor('');
      await clienteConsultas.invalidateQueries({ queryKey: consultaDados().queryKey });
      publicar('sucesso', 'Contato confirmado.');
    },
    onError: (erro) => publicar('erro', mensagemErro(erro)),
  });

  return (
    <main className="container py-4">
      <h1 className="h3 mb-4">Meus dados</h1>

      <Card as="section" className="mb-4" aria-labelledby="dados-cadastrais">
        <Card.Body className="p-4">
          <h2 id="dados-cadastrais" className="h5 mb-3">Dados cadastrais</h2>
          <dl className="row g-3 mb-0">
            <div className="col-sm-6 col-xl-3">
              <dt className="small text-body-secondary">Nome civil</dt>
              <dd className="mb-0">{data.nomeCivil}</dd>
            </div>
            <div className="col-sm-6 col-xl-3">
              <dt className="small text-body-secondary">CPF</dt>
              <dd className="mb-0">{data.cpf}</dd>
            </div>
            <div className="col-sm-6 col-xl-3">
              <dt className="small text-body-secondary">E-mail</dt>
              <dd className="mb-0 text-break">{data.contato.email}</dd>
            </div>
            <div className="col-sm-6 col-xl-3">
              <dt className="small text-body-secondary">Telefone</dt>
              <dd className="mb-0">{data.contato.telefone}</dd>
            </div>
          </dl>
        </Card.Body>
      </Card>

      <div className="row g-4 align-items-start">
        <div className="col-lg-5">
          <Card as="section" aria-labelledby="alterar-senha">
            <Card.Body className="p-4">
              <h2 id="alterar-senha" className="h5 mb-3">Alterar senha</h2>
              <Form onSubmit={(evento) => { evento.preventDefault(); senha.mutate(); }}>
                <Form.Group className="mb-3" controlId="senha-atual">
                  <Form.Label>Senha atual</Form.Label>
                  <Form.Control
                    type="password"
                    autoComplete="current-password"
                    value={atual}
                    required
                    onChange={(evento) => setAtual(evento.target.value)}
                  />
                </Form.Group>
                <Form.Group className="mb-3" controlId="nova-senha">
                  <Form.Label>Nova senha</Form.Label>
                  <Form.Control
                    type="password"
                    autoComplete="new-password"
                    aria-describedby="nova-senha-ajuda"
                    value={nova}
                    minLength={8}
                    required
                    onChange={(evento) => setNova(evento.target.value)}
                  />
                  <Form.Text id="nova-senha-ajuda">Use ao menos 8 caracteres, com letras e números.</Form.Text>
                </Form.Group>
                <Button type="submit" disabled={senha.isPending}>
                  {senha.isPending ? 'Alterando…' : 'Alterar senha'}
                </Button>
              </Form>
            </Card.Body>
          </Card>
        </div>

        <div className="col-lg-7">
          <Card as="section" aria-labelledby="alterar-contato">
            <Card.Body className="p-4">
              <h2 id="alterar-contato" className="h5 mb-3">Alterar contato</h2>
              <Form onSubmit={(evento) => { evento.preventDefault(); contato.mutate(); }}>
                <div className="row g-3 mb-3">
                  <Form.Group className="col-sm-5" controlId="tipo-contato">
                    <Form.Label>Tipo de contato</Form.Label>
                    <Form.Select value={tipo} onChange={(evento) => setTipo(evento.target.value)}>
                      <option value="EMAIL">E-mail</option>
                      <option value="TELEFONE">Telefone</option>
                    </Form.Select>
                  </Form.Group>
                  <Form.Group className="col-sm-7" controlId="novo-contato">
                    <Form.Label>{tipo === 'EMAIL' ? 'Novo e-mail' : 'Novo telefone'}</Form.Label>
                    <Form.Control
                      type={tipo === 'EMAIL' ? 'email' : 'tel'}
                      autoComplete={tipo === 'EMAIL' ? 'email' : 'tel'}
                      value={valor}
                      required
                      onChange={(evento) => setValor(evento.target.value)}
                    />
                  </Form.Group>
                </div>
                <Button type="submit" disabled={contato.isPending || confirmar.isPending}>
                  {contato.isPending ? 'Enviando…' : 'Enviar código'}
                </Button>
              </Form>

              <Form className="border-top mt-4 pt-4" onSubmit={(evento) => { evento.preventDefault(); confirmar.mutate(); }}>
                <h3 className="h6 mb-2">Confirmar contato</h3>
                <p id="confirmar-contato-ajuda" className="small text-body-secondary">
                  Confira o código de 6 dígitos nas suas notificações.
                </p>
                <Form.Group className="mb-3" controlId="codigo-contato">
                  <Form.Label>Código de confirmação</Form.Label>
                  <Form.Control
                    aria-describedby="confirmar-contato-ajuda"
                    autoComplete="one-time-code"
                    inputMode="numeric"
                    pattern="[0-9]{6}"
                    minLength={6}
                    maxLength={6}
                    value={codigo}
                    required
                    onChange={(evento) => setCodigo(evento.target.value.replace(/\D/g, ''))}
                  />
                </Form.Group>
                <Button variant="outline-primary" type="submit" disabled={contato.isPending || confirmar.isPending}>
                  {confirmar.isPending ? 'Confirmando…' : 'Confirmar contato'}
                </Button>
              </Form>
            </Card.Body>
          </Card>
        </div>
      </div>
    </main>
  );
}
