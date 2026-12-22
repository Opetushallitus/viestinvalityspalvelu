#!/bin/bash

echo -----------------------------------------------------------------------------------
echo Asennetaan riippuvuudet pnpm:llä
echo -----------------------------------------------------------------------------------
sudo dnf -y install nodejs
corepack enable pnpm
sudo dnf -y install https://dl.k6.io/rpm/repo.rpm
sudo dnf -y install k6
pnpm ci

echo -----------------------------------------------------------------------------------
echo Generoidaan testidata
echo -----------------------------------------------------------------------------------
node ./generate_test_data.js

echo -----------------------------------------------------------------------------------
echo Ajetaan kuormatesti
echo -----------------------------------------------------------------------------------
k6 run script.js
