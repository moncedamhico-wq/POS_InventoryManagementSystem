package com.scc.model;

public record User (int id, String username, String password, String full_name,String roles, String status){
    @Override
    public String toString(){
        return String.format("[id] %s [%s] (%s) STATUS: %s", id, username,full_name ,roles, status);
    }
}