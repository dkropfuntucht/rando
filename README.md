# rando

If you wanted to listen to
https://www.rollingstone.com/music/music-lists/best-albums-of-all-time-1062063/
it might be nice to have a way to pick a random album every day that remembers
previous picks.

This will do that.

## Usage
Start with all 500 albums:
```
rando -m500
```

Update with one you've already listened to:
```
rando -u453
```

Generate a new number for today:
```
rando
```

## Development
This is mostly done.  Maybe namespaces or different "lists" would be useful.
Building the native binary currently requires Java 21 and GraalVM on the system.
If you want to build the native binary, install those prerequisites and run
```
./scripts/native-build
```

## License

Copyright © 2026 Damon Kropf-Untucht, 2815458 Ontario Inc.

This program and the accompanying materials are made available under the
terms of the Eclipse Public License 2.0 which is available at
http://www.eclipse.org/legal/epl-2.0.

This Source Code may also be made available under the following Secondary
Licenses when the conditions for such availability set forth in the Eclipse
Public License, v. 2.0 are satisfied: GNU General Public License as published by
the Free Software Foundation, either version 2 of the License, or (at your
option) any later version, with the GNU Classpath Exception which is available
at https://www.gnu.org/software/classpath/license.html.
