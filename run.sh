#!/bin/sh

exec mvn exec:java -Dexec.mainClass="cz.vutbr.fit.pdb.project01.App" -Dlogin="xstoff02" -Dpassword="SvHhxWY3" -Dexec.args="$*"
