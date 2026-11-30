package br.edu.vet.vetbackend.entidades;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "auditoria")
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime quando;

    @Column(nullable = false, length = 60)
    private String usuario;

    @Column(nullable = false, length = 10)
    private String metodo;

    @Column(nullable = false, length = 200)
    private String caminho;

    @Column(nullable = false)
    private int status;

    public Long getId() { return id; }
    public LocalDateTime getQuando() { return quando; }
    public void setQuando(LocalDateTime quando) { this.quando = quando; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public String getMetodo() { return metodo; }
    public void setMetodo(String metodo) { this.metodo = metodo; }
    public String getCaminho() { return caminho; }
    public void setCaminho(String caminho) { this.caminho = caminho; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
}
