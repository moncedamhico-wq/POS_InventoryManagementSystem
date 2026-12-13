package com.scc;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.DatabaseInitializer;
import com.scc.dao.UserDao;
import com.scc.ui.Authentication;


import java.util.Scanner;

public class Main {
      static void main(String[] args) {
        DatabaseInitializer.Initialize();

        Scanner scanner = new Scanner(System.in);
        ActivityLogDao logDao = new  ActivityLogDao();
        UserDao userDao = new UserDao();

        Authentication auth = new Authentication(userDao, logDao, scanner);
        auth.start();
        scanner.close();
    }
}