// Dev only, copied into the run folder by modjs_test.py.
global.fieldsStartup = 0;
global.fieldsLoads = 0;
console.log('MODJS-TEST ' + (typeof HeirloomFields === 'undefined' ? 'FAIL' : 'PASS') + ' startup scripts have the global');
HeirloomFields.on('harvest', e => { global.fieldsStartup++; });
