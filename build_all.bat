@echo off
if not exist dist mkdir dist
for %%v in (1.21.1 1.21.4 1.21.5 1.21.6 1.21.11) do (
  call gradle clean build -Pmc=%%v || exit /b 1
  copy /y build\libs\*.jar dist\
)
