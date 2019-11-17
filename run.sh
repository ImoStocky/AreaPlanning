#!/bin/sh

exec mvn exec:java -Dexec.mainClass="cz.vutbr.fit.pdb.app.App" -Dlogin="xstoff02" -Dpassword="SvHhxWY3" -Dexec.args="$*"
